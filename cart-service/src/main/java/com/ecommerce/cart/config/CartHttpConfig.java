package com.ecommerce.cart.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CartPeersProperties.class)
public class CartHttpConfig {

    @Bean
    RestClient productRestClient(CartPeersProperties peers) {
        return RestClient.builder().baseUrl(peers.productUrl()).build();
    }
}
