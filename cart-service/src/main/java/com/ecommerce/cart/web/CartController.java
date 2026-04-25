package com.ecommerce.cart.web;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ecommerce.cart.service.CartService;
import com.ecommerce.cart.service.CartService.Cart;
import com.ecommerce.cart.service.CartService.CartLine;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CartController {

    private final CartService carts;

    public CartController(CartService carts) {
        this.carts = carts;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "cart-service", "status", "ok");
    }

    @PostMapping("/carts")
    public Map<String, String> createCart() {
        return Map.of("cartId", carts.createCart());
    }

    public record AddLineRequest(String sku, int quantity) {
    }

    @PostMapping("/carts/{cartId}/lines")
    public Map<String, Object> addLine(@PathVariable String cartId, @RequestBody AddLineRequest body) {
        Cart cart = carts.addLine(cartId, body.sku(), body.quantity());
        return serialize(cart);
    }

    @GetMapping("/carts/{cartId}")
    public Map<String, Object> getCart(@PathVariable String cartId) {
        return serialize(carts.get(cartId));
    }

    private static Map<String, Object> serialize(Cart cart) {
        BigDecimal subtotal = BigDecimal.ZERO;
        List<Map<String, Object>> lineMaps = new java.util.ArrayList<>();
        for (CartLine line : cart.lines()) {
            subtotal = subtotal.add(line.lineTotal());
            lineMaps.add(
                Map.of(
                    "sku", line.sku(),
                    "quantity", line.quantity(),
                    "unitPrice", line.unitPrice(),
                    "lineTotal", line.lineTotal()
                )
            );
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cartId", cart.cartId());
        m.put("lines", lineMaps);
        m.put("subtotal", subtotal);
        return m;
    }
}
