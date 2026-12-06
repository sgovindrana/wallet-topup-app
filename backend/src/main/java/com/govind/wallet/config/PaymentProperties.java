package com.govind.wallet.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment")
public record PaymentProperties(String currency, Razorpay razorpay, Stripe stripe) {

    public record Razorpay(String keyId, String keySecret, String webhookSecret) {
    }

    public record Stripe(String secretKey, String webhookSecret, String successUrl, String cancelUrl) {
    }
}
