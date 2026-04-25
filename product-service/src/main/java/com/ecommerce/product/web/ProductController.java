package com.ecommerce.product.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ProductController {

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of(
            "service", "product-service",
            "status", "ok"
        );
    }
}
