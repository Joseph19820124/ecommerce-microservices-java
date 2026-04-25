package com.ecommerce.cart.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CartService {

    private final RestClient productClient;
    private final Map<String, Cart> carts = new ConcurrentHashMap<>();

    public CartService(RestClient productRestClient) {
        this.productClient = productRestClient;
    }

    public String createCart() {
        String id = UUID.randomUUID().toString();
        carts.put(id, new Cart(id, new ArrayList<>()));
        return id;
    }

    public Cart get(String cartId) {
        Cart cart = carts.get(cartId);
        if (cart == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "cart not found");
        }
        return cart;
    }

    public Cart addLine(String cartId, String sku, int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "quantity must be positive");
        }
        Cart cart = get(cartId);
        BigDecimal unitPrice = fetchUnitPrice(sku);
        cart.lines().add(new CartLine(sku, quantity, unitPrice));
        return cart;
    }

    private BigDecimal fetchUnitPrice(String sku) {
        try {
            Map<?, ?> body = productClient.get()
                .uri("/api/v1/products/{sku}", sku)
                .retrieve()
                .body(Map.class);
            if (body == null || !body.containsKey("unitPrice")) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "product response invalid");
            }
            return new BigDecimal(body.get("unitPrice").toString());
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "unknown sku " + sku);
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "product-service: " + e.getMessage());
        }
    }

    public record Cart(String cartId, List<CartLine> lines) {
    }

    public record CartLine(String sku, int quantity, BigDecimal unitPrice) {
        public BigDecimal lineTotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }
}
