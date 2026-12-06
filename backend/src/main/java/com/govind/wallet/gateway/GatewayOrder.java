package com.govind.wallet.gateway;

/**
 * @param gatewayOrderId Razorpay order id / Stripe checkout session id
 * @param checkoutUrl    only for redirect based gateways (Stripe)
 */
public record GatewayOrder(String gatewayOrderId, String checkoutUrl) {
}
