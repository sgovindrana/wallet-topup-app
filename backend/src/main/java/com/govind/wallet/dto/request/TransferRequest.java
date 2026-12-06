package com.govind.wallet.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransferRequest(
        @NotBlank(message = "Receiver email is required")
        @Email(message = "Enter a valid email")
        String receiverEmail,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum transfer is 1")
        @Digits(integer = 7, fraction = 2, message = "Invalid amount")
        BigDecimal amount,

        @Size(max = 100)
        String note) {
}
