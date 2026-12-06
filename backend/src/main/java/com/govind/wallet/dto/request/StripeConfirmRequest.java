package com.govind.wallet.dto.request;

import jakarta.validation.constraints.NotBlank;

public record StripeConfirmRequest(@NotBlank String sessionId) {
}
