package com.paymentMicroservice.service;

import com.paymentMicroservice.dto.*;
import com.paymentMicroservice.service.impl.PaymentInvoiceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.kafka.core.KafkaTemplate;

import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.MockitoAnnotations.openMocks;

class PaymentInvoiceServiceImplTest {

    @Mock
    private KafkaTemplate<String, NotificationRequestDTO> kafkaNotificationRequestTemplate;

    @InjectMocks
    private PaymentInvoiceServiceImpl paymentInvoiceService;

    @BeforeEach
    void setUp() {
        openMocks(this);
    }

    @Test
    public void testSendChargeSucceededInvoice() {
        String receiptUrl = "https://example.com/receipt";
        String movementDocumentNumber = "MOV12345";
        String email = "customer@example.com";

        paymentInvoiceService.sendChargeSucceededInvoice(receiptUrl, movementDocumentNumber, email);

        verify(kafkaNotificationRequestTemplate, times(1));
    }

    @Test
    void testRemovePendingMovementRequestByDocumentNumber_Success() {
        String documentNumber = "doc123";

        paymentInvoiceService.removePendingMovementRequestByDocumentNumber(documentNumber);

        assertNull(paymentInvoiceService.removePendingMovementRequestByDocumentNumber(documentNumber));
    }
}
