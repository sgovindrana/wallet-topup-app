package com.govind.wallet.service;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.govind.wallet.exception.InvalidRequestException;
import com.govind.wallet.exception.PaymentVerificationException;
import com.govind.wallet.gateway.RazorpayGateway;
import com.govind.wallet.gateway.StripeGateway;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Webhooks are the source of truth when the user closes the browser
 * before our verify API is called. Signature is always checked first.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final RazorpayGateway razorpayGateway;
    private final StripeGateway stripeGateway;
    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public void handleRazorpayEvent(String rawBody, String signature) {
        if (signature == null || !razorpayGateway.isWebhookSignatureValid(rawBody, signature)) {
            throw new PaymentVerificationException("Invalid Razorpay webhook signature");
        }

        JsonNode root = parse(rawBody);
        String event = root.path("event").asText();
        JsonNode payment = root.path("payload").path("payment").path("entity");
        String orderId = payment.path("order_id").asText(null);
        String paymentId = payment.path("id").asText(null);

        log.info("Razorpay webhook received: {} for order {}", event, orderId);
        if (orderId == null) {
            return;
        }

        switch (event) {
            case "payment.captured" -> paymentService.completeFromWebhook(orderId, paymentId);
            case "payment.failed" -> paymentService.markPaymentFailed(orderId,
                    payment.path("error_description").asText("Payment failed"));
            default -> log.debug("Ignoring Razorpay event {}", event);
        }
    }

    public void handleStripeEvent(String rawBody, String signature) {
        if (signature == null || !stripeGateway.isWebhookSignatureValid(rawBody, signature)) {
            throw new PaymentVerificationException("Invalid Stripe webhook signature");
        }

        JsonNode root = parse(rawBody);
        String type = root.path("type").asText();
        JsonNode session = root.path("data").path("object");
        String sessionId = session.path("id").asText(null);

        log.info("Stripe webhook received: {} for session {}", type, sessionId);
        if (sessionId == null) {
            return;
        }

        switch (type) {
            case "checkout.session.completed" -> {
                if ("paid".equals(session.path("payment_status").asText())) {
                    paymentService.completeFromWebhook(sessionId, session.path("payment_intent").asText(null));
                }
            }
            case "checkout.session.expired" -> paymentService.markPaymentFailed(sessionId, "Checkout session expired");
            default -> log.debug("Ignoring Stripe event {}", type);
        }
    }

    private JsonNode parse(String rawBody) {
        try {
            return objectMapper.readTree(rawBody);
        } catch (JsonProcessingException e) {
            throw new InvalidRequestException("Invalid webhook payload");
        }
    }
}
