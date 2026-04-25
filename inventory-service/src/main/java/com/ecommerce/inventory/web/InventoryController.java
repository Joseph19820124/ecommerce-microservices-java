package com.ecommerce.inventory.web;

import java.util.List;
import java.util.Map;

import com.ecommerce.inventory.service.InventoryService;
import com.ecommerce.inventory.service.InventoryService.Line;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class InventoryController {

    private final InventoryService inventory;

    public InventoryController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "inventory-service", "status", "ok");
    }

    /** Check stock for one SKU (browse / PDP check). */
    @GetMapping("/stock/{sku}")
    public Map<String, Object> stock(@PathVariable String sku) {
        return Map.of("sku", sku, "available", inventory.available(sku));
    }

    @GetMapping("/snapshot")
    public Map<String, Integer> snapshot() {
        return inventory.snapshot();
    }

    public record ReserveRequest(String orderId, List<LineDto> lines) {
    }

    public record LineDto(String sku, int quantity) {
    }

    /** Reserve lines for an order (checkout step). */
    @PostMapping("/reservations")
    public Map<String, Object> reserve(@RequestBody ReserveRequest body) {
        List<Line> lines = body.lines().stream().map(l -> new Line(l.sku(), l.quantity())).toList();
        inventory.reserve(body.orderId(), lines);
        return Map.of("orderId", body.orderId(), "status", "RESERVED");
    }

    @PostMapping("/releases")
    public Map<String, Object> release(@RequestBody Map<String, String> body) {
        String orderId = body.get("orderId");
        inventory.release(orderId);
        return Map.of("orderId", orderId, "status", "RELEASED");
    }
}
