package com.govind.wallet.dto.response;

import java.math.BigDecimal;

import com.govind.wallet.enums.PaymentStatus;

public record PaymentResultResponse(
        Long paymentOrderId,
        PaymentStatus status,
        BigDecimal amount,
        String gatewayPaymentId,
        BigDecimal walletBalance) {
}
