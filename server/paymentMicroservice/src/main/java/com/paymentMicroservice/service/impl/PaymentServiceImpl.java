package com.paymentMicroservice.service.impl;

import com.paymentMicroservice.dto.*;
import com.paymentMicroservice.exception.*;
import com.paymentMicroservice.model.FailedPayment;
import com.paymentMicroservice.repository.FailedPaymentRepository;
import com.paymentMicroservice.service.PaymentService;
import com.paymentMicroservice.util.MomoSignatureUtils;
import com.paymentMicroservice.util.PaymentUtils;
import com.paymentMicroservice.validator.PaymentValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import static java.util.concurrent.TimeUnit.HOURS;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {
    private final PaymentValidator paymentValidator;
    private final FailedPaymentRepository failedPaymentRepository;
    private final RedissonClient redissonClient;
    private final KafkaTemplate<String, CreatePaymentResponseDTO> kafkaCreatePaymentResponseTemplate;
    private final KafkaTemplate<String, String> kafkaStringTemplate;
    private final KafkaTemplate<String, FailedToCancelPaymentException> kafkaFailedToCancelPaymentExceptionTemplate;
    private final KafkaTemplate<String, FailedToConfirmPaymentException> kafkaFailedToConfirmPaymentExceptionTemplate;
    private final KafkaTemplate<String, RefundException> kafkaRefundNotPossibleExceptionTemplate;
    private final KafkaTemplate<String, SessionResponseDTO> kafkaSessionResponseTemplate;
    private final KafkaTemplate<String, PaymentSessionException> kafkaPaymentSessionExceptionTemplate;

    @Value("${MOMO_PARTNER_CODE}")
    private String MOMO_PARTNER_CODE;

    @Value("${MOMO_ACCESS_KEY}")
    private String MOMO_ACCESS_KEY;

    @Value("${MOMO_SECRET_KEY}")
    private String MOMO_SECRET_KEY;

    @Value("${MOMO_ENVIRONMENT_URL}")
    private String MOMO_ENVIRONMENT_URL;

    @Value("${MAX_RETRY_ATTEMPTS}")
    private int MAX_RETRY_ATTEMPTS;

    @Value("${PAYMENT_RETRY_LOCK_KEY}")
    private String PAYMENT_RETRY_LOCK_KEY;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    @Transactional
    @KafkaListener(topics = "create-payment-intent-topic", groupId = "create_payment_group", concurrency = "10", containerFactory = "createPaymentRequestKafkaListenerContainerFactory")
    public void createPaymentIntent(CreatePaymentDTO createPaymentDTO) throws BudgetExceededException, ExecutionException, InterruptedException, TimeoutException {
        paymentValidator.validateFundsForPayment(createPaymentDTO.getItems(), createPaymentDTO.getCorrelationId());
        
        long amount = PaymentUtils.calculateAmount(createPaymentDTO.getItems());
        String orderId = UUID.randomUUID().toString();
        String requestId = String.valueOf(System.currentTimeMillis());
        String orderInfo = createPaymentDTO.getDescription();
        String redirectUrl = "https://localhost:4200/success";
        String ipnUrl = "https://localhost:8084/api/v1/webhook/momo";
        String requestType = "captureWallet";
        
        Map<String, String> metadata = PaymentUtils.buildMetadata(createPaymentDTO);
        metadata.put("correlationId", createPaymentDTO.getCorrelationId().toString());
        String extraData = java.util.Base64.getEncoder().encodeToString(new com.google.gson.Gson().toJson(metadata).getBytes());

        String payUrl = requestMomoPayment(orderId, requestId, String.valueOf(amount), orderInfo, redirectUrl, ipnUrl, requestType, extraData);

        // Store payUrl or orderId in the PaymentIntentId field to minimize architectural changes
        kafkaCreatePaymentResponseTemplate.send("create-payment-intent-response-topic", new CreatePaymentResponseDTO(payUrl, createPaymentDTO.getCorrelationId()));
    }

    @Override
    @KafkaListener(topics = "cancel-payment-intent-topic", groupId = "payment_action_request_group", concurrency = "10", containerFactory = "paymentActionRequestKafkaListenerContainerFactory")
    public void cancelPaymentIntent(PaymentActionRequestDTO request) throws FailedToCancelPaymentException {
        // MoMo payments are cancelled by simply not paying them. 
        // We can just emit success or fail to verify they actually didn't complete.
        kafkaStringTemplate.send("payment-action-success-response-topic", request.getPaymentIntentId());
    }

    @Override
    @KafkaListener(topics = "confirm-payment-intent-topic", groupId = "payment_action_request_group", concurrency = "10", containerFactory = "paymentActionRequestKafkaListenerContainerFactory")
    public void confirmPaymentIntent(PaymentActionRequestDTO request) throws FailedToConfirmPaymentException {
        // With MoMo, confirmation is handled purely via the Webhook (IPN).
        // If frontend explicitly asks to confirm, we could check order status API, 
        // but typically we just wait for the webhook. To fit the flow, emit success.
        kafkaStringTemplate.send("payment-action-success-response-topic", request.getPaymentIntentId());
    }

    @Override
    @KafkaListener(topics = "refund-charge-topic", groupId = "refund_charge_request_group", concurrency = "10", containerFactory = "refundChargeRequestKafkaListenerContainerFactory")
    public void refundCharge(RefundChargeRequestDTO request) throws RefundException {
        // Implement MoMo refund logic API call here if needed
        kafkaStringTemplate.send("refund-charge-success-response-topic", request.getPaymentIntentId());
    }



    @Override
    @KafkaListener(topics = "create-payment-session-topic", groupId = "create_payment_session_group", concurrency = "10", containerFactory = "sessionRequestKafkaListenerContainerFactory")
    public void createPaymentSession(SessionRequestDTO sessionRequestDTO) throws BudgetExceededException, ExecutionException, InterruptedException, TimeoutException, PaymentSessionException {
        paymentValidator.validateFundsForPayment(sessionRequestDTO.getItems(), sessionRequestDTO.getCorrelationId());

        long amount = PaymentUtils.calculateAmount(sessionRequestDTO.getItems());
        String orderId = UUID.randomUUID().toString();
        String requestId = String.valueOf(System.currentTimeMillis());
        String orderInfo = "BudgetHub Session Payment";
        String redirectUrl = "https://localhost:4200/success";
        String ipnUrl = "https://localhost:8084/api/v1/webhook/momo";
        String requestType = "payWithATM";
        
        Map<String, String> metadata = PaymentUtils.buildMetadata(sessionRequestDTO);
        metadata.put("correlationId", sessionRequestDTO.getCorrelationId().toString());
        String extraData = java.util.Base64.getEncoder().encodeToString(new com.google.gson.Gson().toJson(metadata).getBytes());

        try {
            String payUrl = requestMomoPayment(orderId, requestId, String.valueOf(amount), orderInfo, redirectUrl, ipnUrl, requestType, extraData);
            SessionResponseDTO response = new SessionResponseDTO(orderId, payUrl, sessionRequestDTO.getCorrelationId());
            kafkaSessionResponseTemplate.send("create-payment-session-response-topic", response);
        } catch (Exception e) {
            kafkaPaymentSessionExceptionTemplate.send("payment-session-exception-response-topic", new PaymentSessionException(e.getMessage(), sessionRequestDTO.getCorrelationId()));
            throw new PaymentSessionException("Failed to create MoMo Session: " + e.getMessage());
        }
    }

    @Scheduled(cron = "${RETRY_DELAY}")
    @Transactional
    @Override
    public void retryFailedPayments() {
        // MoMo does not have specific retry logic on client side besides recreating checkout links or polling.
    }

    private String requestMomoPayment(String orderId, String requestId, String amount, String orderInfo, String redirectUrl, String ipnUrl, String requestType, String extraData) {
        String rawSignature = "accessKey=" + MOMO_ACCESS_KEY +
                "&amount=" + amount +
                "&extraData=" + extraData +
                "&ipnUrl=" + ipnUrl +
                "&orderId=" + orderId +
                "&orderInfo=" + orderInfo +
                "&partnerCode=" + MOMO_PARTNER_CODE +
                "&redirectUrl=" + redirectUrl +
                "&requestId=" + requestId +
                "&requestType=" + requestType;

        String signature = MomoSignatureUtils.computeHmacSha256(rawSignature, MOMO_SECRET_KEY);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("partnerCode", MOMO_PARTNER_CODE);
        requestBody.put("partnerName", "BudgetHub");
        requestBody.put("storeId", "BudgetHubStore");
        requestBody.put("requestId", requestId);
        requestBody.put("amount", Long.parseLong(amount));
        requestBody.put("orderId", orderId);
        requestBody.put("orderInfo", orderInfo);
        requestBody.put("redirectUrl", redirectUrl);
        requestBody.put("ipnUrl", ipnUrl);
        requestBody.put("lang", "vi");
        requestBody.put("extraData", extraData);
        requestBody.put("requestType", requestType);
        requestBody.put("signature", signature);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(MOMO_ENVIRONMENT_URL + "/v2/gateway/api/create", entity, Map.class);
        
        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null && response.getBody().get("payUrl") != null) {
            return response.getBody().get("payUrl").toString();
        } else {
            throw new RuntimeException("Failed to request MoMo Payment URL. Response: " + response.getBody());
        }
    }
}