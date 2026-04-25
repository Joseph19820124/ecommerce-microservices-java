package com.ecommerce.cart.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CartController {

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of(
            "service", "cart-service",
            "status", "ok"
        );
    }
}
