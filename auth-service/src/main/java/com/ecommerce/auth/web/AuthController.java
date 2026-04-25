package com.ecommerce.auth.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String user = body.getOrDefault("username", "guest");
        return Map.of("token", "demo-token-" + user, "type", "Bearer");
    }

    @GetMapping("/validate")
    public Map<String, Object> validate() {
        return Map.of("valid", true);
    }
}
