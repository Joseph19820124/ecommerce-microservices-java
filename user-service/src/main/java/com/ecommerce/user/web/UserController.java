package com.ecommerce.user.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class UserController {

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "user-service", "status", "ok");
    }

    /** Demo customer for checkout (e2e / UI placeholder). */
    @GetMapping("/customers/{id}")
    public Map<String, Object> customer(@PathVariable String id) {
        return Map.of(
            "customerId", id,
            "displayName", "Demo Customer " + id,
            "tier", "STANDARD"
        );
    }
}
