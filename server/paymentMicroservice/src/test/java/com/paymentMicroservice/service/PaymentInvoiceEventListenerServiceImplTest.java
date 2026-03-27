package com.paymentMicroservice.service;

import com.paymentMicroservice.dto.MovementDTO;
import com.paymentMicroservice.service.impl.PaymentInvoiceEventListenerServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

public class PaymentInvoiceEventListenerServiceImplTest {

    @Mock
    private PaymentInvoiceService paymentInvoiceService;

    @InjectMocks
    private PaymentInvoiceEventListenerServiceImpl paymentInvoiceEventListenerService;

    @BeforeEach
    void setUp() {
        openMocks(this);
    }

    @Test
    void testHandleMovementResponse() {
        MovementDTO movementDTO = mock(MovementDTO.class);
        CompletableFuture<MovementDTO> future = mock(CompletableFuture.class);
        when(paymentInvoiceService.removePendingMovementRequestByDocumentNumber(movementDTO.getDocumentNumber())).thenReturn(future);

        paymentInvoiceEventListenerService.handleMovementResponse(movementDTO);

        verify(paymentInvoiceService, times(1)).removePendingMovementRequestByDocumentNumber(movementDTO.getDocumentNumber());
        verify(future, times(1)).complete(movementDTO);
    }

    @Test
    void testHandleMovementResponse_withNullFuture() {
        MovementDTO movementDTO = mock(MovementDTO.class);
        when(paymentInvoiceService.removePendingMovementRequestByDocumentNumber(movementDTO.getDocumentNumber())).thenReturn(null);

        paymentInvoiceEventListenerService.handleMovementResponse(movementDTO);

        verify(paymentInvoiceService, times(1)).removePendingMovementRequestByDocumentNumber(movementDTO.getDocumentNumber());
    }
}
