package com.ecommerce.inventory.service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {

    private final Map<String, Integer> available = new ConcurrentHashMap<>();
    /** orderId -> reserved lines (idempotent reserve). */
    private final Map<String, List<Line>> reservations = new ConcurrentHashMap<>();

    public InventoryService() {
        available.put("DEMO-PHONE", 50);
        available.put("DEMO-KEYBOARD", 120);
        available.put("DEMO-MOUSE", 200);
    }

    public record Line(String sku, int quantity) {
    }

    public int available(String sku) {
        return available.getOrDefault(sku, 0);
    }

    public Map<String, Integer> snapshot() {
        return Map.copyOf(available);
    }

    /** Reserve stock for an order (idempotent for same orderId). */
    public synchronized void reserve(String orderId, List<Line> lines) {
        if (reservations.containsKey(orderId)) {
            return;
        }
        for (Line line : lines) {
            int have = available.getOrDefault(line.sku(), 0);
            if (have < line.quantity()) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock for sku " + line.sku() + " need " + line.quantity() + " have " + have
                );
            }
        }
        for (Line line : lines) {
            available.merge(line.sku(), -line.quantity(), Integer::sum);
        }
        reservations.put(orderId, List.copyOf(lines));
    }

    /** Release reservation (e.g. order cancelled). */
    public synchronized void release(String orderId) {
        List<Line> lines = reservations.remove(orderId);
        if (lines == null) {
            return;
        }
        for (Line line : lines) {
            available.merge(line.sku(), line.quantity(), Integer::sum);
        }
    }
}
