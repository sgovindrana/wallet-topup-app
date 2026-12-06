package com.govind.wallet.gateway;

import com.govind.wallet.entity.PaymentOrder;
import com.govind.wallet.enums.PaymentGatewayType;

/**
 * Common contract for every payment provider. Adding a new provider
 * (PayPal, Paytm etc.) means adding one more implementation of this.
 */
public interface PaymentGateway {

    PaymentGatewayType getType();

    GatewayOrder createOrder(PaymentOrder paymentOrder);
}
