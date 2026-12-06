package com.govind.wallet.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.wallet")
public record WalletProperties(BigDecimal minTopup, BigDecimal maxTopup) {
}
