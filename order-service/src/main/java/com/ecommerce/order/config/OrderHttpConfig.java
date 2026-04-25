package com.ecommerce.order.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(OrderPeersProperties.class)
public class OrderHttpConfig {

    @Bean
    @Qualifier("orderCart")
    RestClient orderCartClient(OrderPeersProperties p) {
        return RestClient.builder().baseUrl(p.cartUrl()).build();
    }

    @Bean
    @Qualifier("orderInventory")
    RestClient orderInventoryClient(OrderPeersProperties p) {
        return RestClient.builder().baseUrl(p.inventoryUrl()).build();
    }

    @Bean
    @Qualifier("orderPayment")
    RestClient orderPaymentClient(OrderPeersProperties p) {
        return RestClient.builder().baseUrl(p.paymentUrl()).build();
    }

    @Bean
    @Qualifier("orderShipping")
    RestClient orderShippingClient(OrderPeersProperties p) {
        return RestClient.builder().baseUrl(p.shippingUrl()).build();
    }

    @Bean
    @Qualifier("orderNotification")
    RestClient orderNotificationClient(OrderPeersProperties p) {
        return RestClient.builder().baseUrl(p.notificationUrl()).build();
    }
}
