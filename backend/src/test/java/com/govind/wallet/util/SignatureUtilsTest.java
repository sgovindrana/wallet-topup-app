package com.govind.wallet.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SignatureUtilsTest {

    @Test
    void hmacSha256_matchesKnownValue() {
        // expected value: echo -n "order_123|pay_456" | openssl dgst -sha256 -hmac "test_secret"
        String signature = SignatureUtils.hmacSha256Hex("order_123|pay_456", "test_secret");

        assertThat(signature).isEqualTo("6c343620f1910da483982cf25b9dc33d709afdd25930f08964ef60b65aefa831");
    }

    @Test
    void differentSecret_givesDifferentSignature() {
        String one = SignatureUtils.hmacSha256Hex("order_123|pay_456", "secret_one");
        String two = SignatureUtils.hmacSha256Hex("order_123|pay_456", "secret_two");

        assertThat(one).isNotEqualTo(two);
    }

    @Test
    void matches_handlesNullAndMismatch() {
        assertThat(SignatureUtils.matches("abc", "abc")).isTrue();
        assertThat(SignatureUtils.matches("abc", "abd")).isFalse();
        assertThat(SignatureUtils.matches("abc", null)).isFalse();
    }
}
