package com.ecommerce.search.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ecommerce.peers")
public record SearchPeersProperties(String productUrl) {
}
