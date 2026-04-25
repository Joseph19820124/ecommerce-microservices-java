package com.ecommerce.cart.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ecommerce.peers")
public record CartPeersProperties(String productUrl) {
}
