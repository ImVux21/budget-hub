package com.portalMicroservice.service;

import com.portalMicroservice.dto.payment.CreatePaymentResponseDTO;
import com.portalMicroservice.dto.payment.SessionResponseDTO;

import com.portalMicroservice.exception.budget.BudgetExceededException;
import com.portalMicroservice.exception.payment.*;

public interface PaymentEventListenerService {
    void handleFailedToCancelPaymentExceptionResponse(FailedToCancelPaymentException errorPayload);
    void handleFailedToConfirmPaymentExceptionResponse(FailedToConfirmPaymentException errorPayload);

    void handleSuccessRefundResponse(String id);
    void handleSuccessPaymentActionResponse(String id);
    void handleCreatePaymentResponse(CreatePaymentResponseDTO response);
    void handleBudgetExceededForPaymentExceptionResponse(BudgetExceededException errorPayload);
    void handleRefundExceptionResponse(RefundException errorPayload);

    void handlePaymentSessionResponse(SessionResponseDTO response);
    void handlePaymentSessionException(PaymentSessionException errorPayload);
}
