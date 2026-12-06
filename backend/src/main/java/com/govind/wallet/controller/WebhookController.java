package com.govind.wallet.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.govind.wallet.service.WebhookService;

import lombok.RequiredArgsConstructor;

/**
 * Body is taken as raw String because the signature is calculated on the
 * exact bytes the gateway sent. Parsing it into an object first would break it.
 */
@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookService webhookService;

    @PostMapping("/razorpay")
    public ResponseEntity<Void> razorpay(@RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        webhookService.handleRazorpayEvent(payload, signature);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/stripe")
    public ResponseEntity<Void> stripe(@RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
        webhookService.handleStripeEvent(payload, signature);
        return ResponseEntity.ok().build();
    }
}
