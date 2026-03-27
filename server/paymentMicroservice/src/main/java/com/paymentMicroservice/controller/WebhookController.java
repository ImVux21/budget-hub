package com.paymentMicroservice.controller;

import com.paymentMicroservice.service.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/webhook")
@Tag(name = "Webhook Controller", description = "Handles MoMo webhook events")
public class WebhookController {

    private final WebhookService webhookService;

    @Operation(summary = "Handle MoMo webhook events",
            description = "Processes events received from MoMo IPN.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Event successfully processed or acknowledged"),
            @ApiResponse(responseCode = "400", description = "Invalid validation signature"),
            @ApiResponse(responseCode = "500", description = "Internal server error during event processing")
    })
    @PostMapping("/momo")
    public ResponseEntity<Void> handleMomoEvents(@RequestBody Map<String, Object> payload) {
        try {
            webhookService.handleWebhookEvents(payload);
            // Always return HTTP 204 No Content for successful receipt of Webhook
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}