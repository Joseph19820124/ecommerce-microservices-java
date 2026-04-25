package com.ecommerce.search.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(SearchPeersProperties.class)
public class SearchHttpConfig {

    @Bean
    @Qualifier("searchProduct")
    RestClient searchProductClient(SearchPeersProperties peers) {
        return RestClient.builder().baseUrl(peers.productUrl()).build();
    }
}
