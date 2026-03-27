package com.paymentMicroservice.controller;

import com.paymentMicroservice.service.WebhookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class WebhookControllerTest {

    @Mock
    private WebhookService webhookService;

    @InjectMocks
    private WebhookController webhookController;

    private MockMvc mockMvc;

    @BeforeEach
    public void setUp() {
        openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(webhookController).build();
    }

    @Test
    public void testHandleMomoEvents_Success() throws Exception {
        String payload = "{\"event\":\"payment_success\"}";

        doNothing().when(webhookService).handleWebhookEvents(anyMap());

        mockMvc.perform(post("/api/v1/webhook/momo")
                        .content(payload)
                        .contentType("application/json"))
                .andExpect(status().isNoContent());

        verify(webhookService, times(1)).handleWebhookEvents(anyMap());
    }

    @Test
    public void testHandleMomoEvents_InvalidPayload() throws Exception {
        doThrow(new RuntimeException("Invalid Signature")).when(webhookService).handleWebhookEvents(anyMap());

        mockMvc.perform(post("/api/v1/webhook/momo")
                        .content("{\"event\":\"invalid\"}")
                        .contentType("application/json"))
                .andExpect(status().isBadRequest());

        verify(webhookService, times(1)).handleWebhookEvents(anyMap());
    }
}