package com.ecommerce.payment.service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class PaymentLedger {

    public record Charge(String paymentId, String orderId, BigDecimal amount, String currency, String status) {
    }

    private final Map<String, Charge> byOrder = new ConcurrentHashMap<>();

    public synchronized Charge charge(String orderId, BigDecimal amount, String currency) {
        if (byOrder.containsKey(orderId)) {
            return byOrder.get(orderId);
        }
        String paymentId = "pay-" + UUID.randomUUID();
        Charge c = new Charge(paymentId, orderId, amount, currency, "CAPTURED");
        byOrder.put(orderId, c);
        return c;
    }

    public Charge findByOrder(String orderId) {
        return byOrder.get(orderId);
    }
}
