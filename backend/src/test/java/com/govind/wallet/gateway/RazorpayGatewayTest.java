package com.govind.wallet.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.govind.wallet.config.PaymentProperties;
import com.govind.wallet.util.SignatureUtils;
import com.razorpay.RazorpayClient;

class RazorpayGatewayTest {

    private static final String KEY_SECRET = "test_key_secret";
    private static final String WEBHOOK_SECRET = "test_webhook_secret";

    private RazorpayGateway gateway;

    @BeforeEach
    void setUp() {
        PaymentProperties properties = new PaymentProperties("INR",
                new PaymentProperties.Razorpay("rzp_test_key", KEY_SECRET, WEBHOOK_SECRET),
                new PaymentProperties.Stripe("sk_test", "whsec", "http://ok", "http://cancel"));
        gateway = new RazorpayGateway(mock(RazorpayClient.class), properties);
    }

    @Test
    void validSignature_isAccepted() {
        String signature = SignatureUtils.hmacSha256Hex("order_1|pay_1", KEY_SECRET);

        assertThat(gateway.isPaymentSignatureValid("order_1", "pay_1", signature)).isTrue();
    }

    @Test
    void tamperedPaymentId_isRejected() {
        String signature = SignatureUtils.hmacSha256Hex("order_1|pay_1", KEY_SECRET);

        assertThat(gateway.isPaymentSignatureValid("order_1", "pay_fake", signature)).isFalse();
    }

    @Test
    void webhookSignature_usesWebhookSecret() {
        String body = "{\"event\":\"payment.captured\"}";
        String signature = SignatureUtils.hmacSha256Hex(body, WEBHOOK_SECRET);

        assertThat(gateway.isWebhookSignatureValid(body, signature)).isTrue();
        assertThat(gateway.isWebhookSignatureValid(body + " ", signature)).isFalse();
    }
}
