package com.govind.wallet.gateway;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.govind.wallet.enums.PaymentGatewayType;
import com.govind.wallet.exception.InvalidRequestException;

@Component
public class PaymentGatewayResolver {

    private final Map<PaymentGatewayType, PaymentGateway> gateways = new EnumMap<>(PaymentGatewayType.class);

    public PaymentGatewayResolver(List<PaymentGateway> gatewayList) {
        gatewayList.forEach(gateway -> gateways.put(gateway.getType(), gateway));
    }

    public PaymentGateway resolve(PaymentGatewayType type) {
        PaymentGateway gateway = gateways.get(type);
        if (gateway == null) {
            throw new InvalidRequestException("Payment gateway not supported: " + type);
        }
        return gateway;
    }
}
