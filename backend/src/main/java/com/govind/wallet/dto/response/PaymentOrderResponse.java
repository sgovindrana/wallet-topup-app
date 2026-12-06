package com.govind.wallet.dto.response;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.govind.wallet.enums.PaymentGatewayType;

/**
 * Razorpay: frontend uses keyId + gatewayOrderId to open checkout popup.
 * Stripe: frontend redirects the user to checkoutUrl.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentOrderResponse(
        Long paymentOrderId,
        PaymentGatewayType gateway,
        String gatewayOrderId,
        BigDecimal amount,
        long amountInPaise,
        String currency,
        String keyId,
        String checkoutUrl) {
}
