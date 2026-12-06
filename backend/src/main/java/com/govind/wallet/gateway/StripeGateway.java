package com.govind.wallet.gateway;

import org.springframework.stereotype.Component;

import com.govind.wallet.config.PaymentProperties;
import com.govind.wallet.entity.PaymentOrder;
import com.govind.wallet.enums.PaymentGatewayType;
import com.govind.wallet.exception.PaymentGatewayException;
import com.govind.wallet.util.MoneyUtils;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class StripeGateway implements PaymentGateway {

    private static final String PAID = "paid";

    private final PaymentProperties paymentProperties;

    @Override
    public PaymentGatewayType getType() {
        return PaymentGatewayType.STRIPE;
    }

    @Override
    public GatewayOrder createOrder(PaymentOrder paymentOrder) {
        PaymentProperties.Stripe stripe = paymentProperties.stripe();

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(stripe.successUrl())
                .setCancelUrl(stripe.cancelUrl())
                .setClientReferenceId(String.valueOf(paymentOrder.getId()))
                .putMetadata("paymentOrderId", String.valueOf(paymentOrder.getId()))
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(paymentOrder.getCurrency().toLowerCase())
                                .setUnitAmount(MoneyUtils.toPaise(paymentOrder.getAmount()))
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("Wallet top-up")
                                        .build())
                                .build())
                        .build())
                .build();

        try {
            Session session = Session.create(params);
            log.info("Stripe session {} created for paymentOrder {}", session.getId(), paymentOrder.getId());
            return new GatewayOrder(session.getId(), session.getUrl());
        } catch (StripeException e) {
            throw new PaymentGatewayException("Unable to create Stripe checkout session", e);
        }
    }

    /** Ask Stripe directly instead of trusting the redirect query param. */
    public StripeSessionStatus fetchSessionStatus(String sessionId) {
        try {
            Session session = Session.retrieve(sessionId);
            return new StripeSessionStatus(
                    session.getId(),
                    PAID.equals(session.getPaymentStatus()),
                    session.getPaymentIntent());
        } catch (StripeException e) {
            throw new PaymentGatewayException("Unable to fetch Stripe session", e);
        }
    }

    public boolean isWebhookSignatureValid(String rawBody, String signatureHeader) {
        try {
            Webhook.constructEvent(rawBody, signatureHeader, paymentProperties.stripe().webhookSecret());
            return true;
        } catch (SignatureVerificationException e) {
            return false;
        }
    }

    public record StripeSessionStatus(String sessionId, boolean paid, String paymentIntentId) {
    }
}
