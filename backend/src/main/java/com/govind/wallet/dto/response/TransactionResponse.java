package com.govind.wallet.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.govind.wallet.entity.WalletTransaction;
import com.govind.wallet.enums.PaymentGatewayType;
import com.govind.wallet.enums.TransactionCategory;
import com.govind.wallet.enums.TransactionType;

public record TransactionResponse(
        Long id,
        TransactionType type,
        TransactionCategory category,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String description,
        PaymentGatewayType gateway,
        String referenceId,
        LocalDateTime createdAt) {

    public static TransactionResponse from(WalletTransaction txn) {
        return new TransactionResponse(
                txn.getId(),
                txn.getType(),
                txn.getCategory(),
                txn.getAmount(),
                txn.getBalanceAfter(),
                txn.getDescription(),
                txn.getGateway(),
                txn.getReferenceId(),
                txn.getCreatedAt());
    }
}
