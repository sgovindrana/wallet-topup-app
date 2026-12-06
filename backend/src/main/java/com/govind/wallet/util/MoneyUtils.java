package com.govind.wallet.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyUtils {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private MoneyUtils() {
    }

    public static BigDecimal normalize(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /** Both gateways expect the amount in the smallest unit (paise for INR). */
    public static long toPaise(BigDecimal amount) {
        return normalize(amount).multiply(HUNDRED).longValueExact();
    }

    public static BigDecimal fromPaise(long paise) {
        return BigDecimal.valueOf(paise).divide(HUNDRED).setScale(2, RoundingMode.HALF_UP);
    }
}
