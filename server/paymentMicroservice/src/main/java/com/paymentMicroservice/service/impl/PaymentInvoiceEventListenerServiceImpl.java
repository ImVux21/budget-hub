package com.paymentMicroservice.service.impl;

import com.paymentMicroservice.dto.MovementDTO;
import com.paymentMicroservice.service.PaymentInvoiceEventListenerService;
import com.paymentMicroservice.service.PaymentInvoiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class PaymentInvoiceEventListenerServiceImpl implements PaymentInvoiceEventListenerService {
    private final PaymentInvoiceService paymentInvoiceService;

    @Override
    @KafkaListener(topics = "movement-payment-response", groupId = "movement_payment_response_group", concurrency = "10", containerFactory = "movementKafkaListenerContainerFactory")
    public void handleMovementResponse(MovementDTO movementDTO) {
        CompletableFuture<MovementDTO> future = paymentInvoiceService.removePendingMovementRequestByDocumentNumber(movementDTO.getDocumentNumber());
        if (future != null) {
            future.complete(movementDTO);
        }
    }
}
