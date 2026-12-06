package com.govind.wallet.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class MoneyUtilsTest {

    @Test
    void toPaise_convertsRupees() {
        assertThat(MoneyUtils.toPaise(new BigDecimal("500"))).isEqualTo(50000L);
        assertThat(MoneyUtils.toPaise(new BigDecimal("199.99"))).isEqualTo(19999L);
    }

    @Test
    void fromPaise_convertsBack() {
        assertThat(MoneyUtils.fromPaise(50000L)).isEqualByComparingTo("500.00");
    }
}
