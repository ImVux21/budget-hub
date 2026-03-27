package com.paymentMicroservice.service;

import com.paymentMicroservice.dto.*;
import com.paymentMicroservice.exception.*;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

public interface PaymentService {
    void createPaymentIntent(CreatePaymentDTO createPaymentDTO) throws BudgetExceededException, ExecutionException, InterruptedException, TimeoutException;
    void cancelPaymentIntent(PaymentActionRequestDTO request) throws FailedToCancelPaymentException;
    void confirmPaymentIntent(PaymentActionRequestDTO request) throws FailedToConfirmPaymentException;
    void retryFailedPayments();
    void refundCharge(RefundChargeRequestDTO request) throws RefundException;
    void createPaymentSession(SessionRequestDTO sessionRequestDTO) throws BudgetExceededException, ExecutionException, InterruptedException, TimeoutException, PaymentSessionException;
}