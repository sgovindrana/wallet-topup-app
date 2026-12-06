package com.govind.wallet.dto.request;

import java.math.BigDecimal;

import com.govind.wallet.enums.PaymentGatewayType;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreatePaymentOrderRequest(
        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be greater than zero")
        @Digits(integer = 7, fraction = 2, message = "Invalid amount")
        BigDecimal amount,

        @NotNull(message = "Payment gateway is required")
        PaymentGatewayType gateway) {
}
