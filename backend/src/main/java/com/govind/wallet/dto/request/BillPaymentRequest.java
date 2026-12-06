package com.govind.wallet.dto.request;

import java.math.BigDecimal;

import com.govind.wallet.enums.BillType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BillPaymentRequest(
        @NotNull(message = "Bill type is required")
        BillType billType,

        @NotBlank(message = "Account / mobile number is required")
        @Size(max = 30)
        String accountNumber,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum amount is 1")
        @Digits(integer = 7, fraction = 2, message = "Invalid amount")
        BigDecimal amount) {
}
