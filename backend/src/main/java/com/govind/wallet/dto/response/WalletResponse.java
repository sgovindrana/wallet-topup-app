package com.govind.wallet.dto.response;

import java.math.BigDecimal;

public record WalletResponse(Long walletId, Long userId, String userName, String email, BigDecimal balance) {
}
