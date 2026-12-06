package com.govind.wallet.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.stripe.Stripe;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class GatewayClientConfig {

    private final PaymentProperties paymentProperties;

    @Bean
    public RazorpayClient razorpayClient() throws RazorpayException {
        PaymentProperties.Razorpay razorpay = paymentProperties.razorpay();
        return new RazorpayClient(razorpay.keyId(), razorpay.keySecret());
    }

    @PostConstruct
    void initStripe() {
        Stripe.apiKey = paymentProperties.stripe().secretKey();
    }
}
