package com.paymentMicroservice.service;

import com.paymentMicroservice.dto.MovementDTO;

public interface PaymentInvoiceEventListenerService {
    void handleMovementResponse(MovementDTO movementDTO);
}