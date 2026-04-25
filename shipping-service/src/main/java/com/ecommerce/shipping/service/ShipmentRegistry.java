package com.ecommerce.shipping.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class ShipmentRegistry {

    public record Shipment(String orderId, String trackingNumber, String status) {
    }

    private final Map<String, Shipment> byOrder = new ConcurrentHashMap<>();

    public Shipment create(String orderId, String address) {
        if (byOrder.containsKey(orderId)) {
            return byOrder.get(orderId);
        }
        String tracking = "TRK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Shipment s = new Shipment(orderId, tracking, "IN_TRANSIT");
        byOrder.put(orderId, s);
        return s;
    }

    public Shipment get(String orderId) {
        return byOrder.get(orderId);
    }
}
