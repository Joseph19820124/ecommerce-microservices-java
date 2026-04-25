package com.ecommerce.payment.web;

import java.math.BigDecimal;
import java.util.Map;

import com.ecommerce.payment.service.PaymentLedger;
import com.ecommerce.payment.service.PaymentLedger.Charge;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private final PaymentLedger ledger;

    public PaymentController(PaymentLedger ledger) {
        this.ledger = ledger;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "payment-service", "status", "ok");
    }

    public record ChargeRequest(String orderId, BigDecimal amount, String currency) {
    }

    @PostMapping("/charges")
    public Charge charge(@RequestBody ChargeRequest body) {
        String currency = body.currency() == null ? "USD" : body.currency();
        return ledger.charge(body.orderId(), body.amount(), currency);
    }

    @GetMapping("/charges/by-order/{orderId}")
    public ResponseEntity<Charge> byOrder(@PathVariable String orderId) {
        Charge c = ledger.findByOrder(orderId);
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(c);
    }
}
