package com.govind.wallet.gateway;

import org.json.JSONObject;
import org.springframework.stereotype.Component;

import com.govind.wallet.config.PaymentProperties;
import com.govind.wallet.entity.PaymentOrder;
import com.govind.wallet.enums.PaymentGatewayType;
import com.govind.wallet.exception.PaymentGatewayException;
import com.govind.wallet.util.MoneyUtils;
import com.govind.wallet.util.SignatureUtils;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RazorpayGateway implements PaymentGateway {

    private final RazorpayClient razorpayClient;
    private final PaymentProperties paymentProperties;

    @Override
    public PaymentGatewayType getType() {
        return PaymentGatewayType.RAZORPAY;
    }

    @Override
    public GatewayOrder createOrder(PaymentOrder paymentOrder) {
        JSONObject request = new JSONObject();
        request.put("amount", MoneyUtils.toPaise(paymentOrder.getAmount()));
        request.put("currency", paymentOrder.getCurrency());
        request.put("receipt", "wallet_topup_" + paymentOrder.getId());
        request.put("notes", new JSONObject().put("paymentOrderId", paymentOrder.getId()));

        try {
            Order order = razorpayClient.orders.create(request);
            String orderId = order.get("id");
            log.info("Razorpay order {} created for paymentOrder {}", orderId, paymentOrder.getId());
            return new GatewayOrder(orderId, null);
        } catch (RazorpayException e) {
            throw new PaymentGatewayException("Unable to create Razorpay order", e);
        }
    }

    /**
     * Razorpay signs "order_id|payment_id" with our key secret.
     * If we get the same signature, the payment really came from Razorpay.
     */
    public boolean isPaymentSignatureValid(String orderId, String paymentId, String signature) {
        String payload = orderId + "|" + paymentId;
        String expected = SignatureUtils.hmacSha256Hex(payload, paymentProperties.razorpay().keySecret());
        return SignatureUtils.matches(expected, signature);
    }

    /** Webhook body is signed with the webhook secret set in Razorpay dashboard. */
    public boolean isWebhookSignatureValid(String rawBody, String signature) {
        String expected = SignatureUtils.hmacSha256Hex(rawBody, paymentProperties.razorpay().webhookSecret());
        return SignatureUtils.matches(expected, signature);
    }

    public String getKeyId() {
        return paymentProperties.razorpay().keyId();
    }
}
