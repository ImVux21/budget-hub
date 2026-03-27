package com.paymentMicroservice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentMicroservice.dto.MovementDTO;
import com.paymentMicroservice.dto.MovementUpdateStatusRequestDTO;
import com.paymentMicroservice.enumerators.MovementType;
import com.paymentMicroservice.service.PaymentInvoiceService;
import com.paymentMicroservice.service.WebhookService;
import com.paymentMicroservice.util.MomoSignatureUtils;
import com.paymentMicroservice.util.WebhookUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static com.paymentMicroservice.enumerators.MovementStatus.*;
import static com.paymentMicroservice.enumerators.MovementType.DEBIT;

@Service
@Slf4j
@RequiredArgsConstructor
public class WebhookServiceImpl implements WebhookService {
    private final PaymentInvoiceService paymentInvoiceService;
    private final KafkaTemplate<String, MovementDTO> kafkaMovementTemplate;
    private final KafkaTemplate<String, MovementUpdateStatusRequestDTO> kafkaMovementUpdateStatusRequestTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${MOMO_PARTNER_CODE}")
    private String MOMO_PARTNER_CODE;

    @Value("${MOMO_ACCESS_KEY}")
    private String MOMO_ACCESS_KEY;

    @Value("${MOMO_SECRET_KEY}")
    private String MOMO_SECRET_KEY;

    @Override
    public void handleWebhookEvents(Map<String, Object> payload) throws Exception {
        if (!validateSignature(payload)) {
            log.warn("Invalid MoMo signature in webhook payload.");
            throw new IllegalArgumentException("Invalid signature");
        }

        int resultCode = (int) payload.getOrDefault("resultCode", -1);
        String orderId = (String) payload.get("orderId");
        String extraData = (String) payload.getOrDefault("extraData", "");

        if (resultCode == 0) {
            handleSuccessfulPayment(orderId, extraData);
        } else {
            handleFailedPayment(orderId);
        }
    }

    private boolean validateSignature(Map<String, Object> payload) {
        String accessKey = MOMO_ACCESS_KEY;
        String amount = String.valueOf(payload.get("amount"));
        String extraData = (String) payload.get("extraData");
        String message = (String) payload.get("message");
        String orderId = (String) payload.get("orderId");
        String orderInfo = (String) payload.get("orderInfo");
        String orderType = (String) payload.get("orderType");
        String partnerCode = (String) payload.get("partnerCode");
        String payType = (String) payload.get("payType");
        String requestId = (String) payload.get("requestId");
        String responseTime = String.valueOf(payload.get("responseTime"));
        String resultCode = String.valueOf(payload.get("resultCode"));
        String transId = String.valueOf(payload.get("transId"));

        String rawSignature = "accessKey=" + accessKey +
                "&amount=" + amount +
                "&extraData=" + extraData +
                "&message=" + message +
                "&orderId=" + orderId +
                "&orderInfo=" + orderInfo +
                "&orderType=" + orderType +
                "&partnerCode=" + partnerCode +
                "&payType=" + payType +
                "&requestId=" + requestId +
                "&responseTime=" + responseTime +
                "&resultCode=" + resultCode +
                "&transId=" + transId;

        String expectedSignature = MomoSignatureUtils.computeHmacSha256(rawSignature, MOMO_SECRET_KEY);
        String providedSignature = (String) payload.get("signature");

        return expectedSignature.equals(providedSignature);
    }

    private void handleSuccessfulPayment(String orderId, String extraDataBase64) {
        log.info("MoMo Payment succeeded for order: {}", orderId);
        try {
            // Decode metadata
            String jsonMetadata = new String(Base64.getDecoder().decode(extraDataBase64));
            Map<String, String> metadata = objectMapper.readValue(jsonMetadata, new TypeReference<>() {});
            
            // 1. Create Movement
            createMovement(orderId, metadata);
            
            // 2. Update status mapping equivalently to what handleChargeApprovedAction did
            kafkaMovementUpdateStatusRequestTemplate.send("update-movement-status", orderId,
                    WebhookUtils.buildMovementUpdateRequestDTO(PROCESSING, orderId));
            kafkaMovementUpdateStatusRequestTemplate.send("update-movement-status", orderId,
                    WebhookUtils.buildMovementUpdateRequestDTO(SUCCEEDED, orderId));
            
            // 3. Trigger invoice email
            String receiptEmail = metadata.get("receipt_email");
            if (receiptEmail != null && !receiptEmail.isEmpty()) {
                paymentInvoiceService.sendChargeSucceededInvoice("https://momo.vn", orderId, receiptEmail);
            }
            
        } catch (Exception e) {
            log.error("Failed to process success for MoMo order {}: {}", orderId, e.getMessage());
        }
    }

    private void handleFailedPayment(String orderId) {
        log.info("MoMo Payment failed or canceled for order: {}", orderId);
        kafkaMovementUpdateStatusRequestTemplate.send("update-movement-status", orderId,
                WebhookUtils.buildMovementUpdateRequestDTO(CANCELED, orderId));
    }

    private void createMovement(String orderId, Map<String, String> metadata) throws JsonProcessingException {
        Map<String, UUID> parsedItems = WebhookUtils.parseItemsMetadata(metadata);

        MovementDTO movementDTO = new MovementDTO();
        movementDTO.setDescription(metadata.get("description"));
        // Using orderId as the unique document number representing the payment intent
        movementDTO.setDocumentNumber(orderId);
        movementDTO.setDateOfEmission(LocalDate.now());

        if(metadata.containsKey("movement_type")){
            movementDTO.setType(MovementType.valueOf(metadata.get("movement_type")));
        } else {
            movementDTO.setType(DEBIT);
        }
        
        movementDTO.setIvaRate(Double.parseDouble(metadata.getOrDefault("iva_rate", "0")));
        movementDTO.setValueWithoutIva(Double.parseDouble(metadata.getOrDefault("total_amount", "0")));

        if (parsedItems.containsKey("budgetTypeId") && parsedItems.get("budgetTypeId") != null) {
            movementDTO.setBudgetTypeId(parsedItems.get("budgetTypeId"));
        } else if (parsedItems.containsKey("budgetSubtypeId") && parsedItems.get("budgetSubtypeId") != null) {
            movementDTO.setBudgetSubtypeId(parsedItems.get("budgetSubtypeId"));
        }
        
        if (parsedItems.containsKey("supplierId") && parsedItems.get("supplierId") != null) {
            movementDTO.setSupplierId(parsedItems.get("supplierId"));
        }
        
        kafkaMovementTemplate.send("create-movement", orderId, movementDTO);
    }
}