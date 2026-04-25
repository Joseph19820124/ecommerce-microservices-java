package com.ecommerce.shipping.web;

import java.util.Map;

import com.ecommerce.shipping.service.ShipmentRegistry;
import com.ecommerce.shipping.service.ShipmentRegistry.Shipment;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ShippingController {

    private final ShipmentRegistry shipments;

    public ShippingController(ShipmentRegistry shipments) {
        this.shipments = shipments;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "shipping-service", "status", "ok");
    }

    public record ShipmentRequest(String orderId, String address) {
    }

    @PostMapping("/shipments")
    public Shipment ship(@RequestBody ShipmentRequest body) {
        return shipments.create(body.orderId(), body.address());
    }

    @GetMapping("/shipments/by-order/{orderId}")
    public ResponseEntity<Shipment> byOrder(@PathVariable String orderId) {
        Shipment s = shipments.get(orderId);
        if (s == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(s);
    }
}
