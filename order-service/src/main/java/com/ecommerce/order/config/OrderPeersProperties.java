package com.ecommerce.order.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ecommerce.peers")
public record OrderPeersProperties(
    String cartUrl,
    String inventoryUrl,
    String paymentUrl,
    String shippingUrl,
    String notificationUrl
) {
}
