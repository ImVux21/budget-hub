package com.paymentMicroservice.service;

import java.util.Map;

public interface WebhookService {
    void handleWebhookEvents(Map<String, Object> payload) throws Exception;
}