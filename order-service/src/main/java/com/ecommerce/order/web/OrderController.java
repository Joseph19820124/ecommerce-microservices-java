package com.ecommerce.order.web;

import java.util.List;
import java.util.Map;

import com.ecommerce.order.domain.OrderRecord;
import com.ecommerce.order.service.OrderWorkflowService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class OrderController {

    private final OrderWorkflowService orders;

    public OrderController(OrderWorkflowService orders) {
        this.orders = orders;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "order-service", "status", "ok");
    }

    public record CreateOrderRequest(String cartId, String customerId) {
    }

    /** Create order from cart + reserve inventory (checkout). */
    @PostMapping("/orders")
    public OrderRecord create(@RequestBody CreateOrderRequest body) {
        return orders.createFromCart(body.cartId(), body.customerId() == null ? "guest" : body.customerId());
    }

    @GetMapping("/orders/{orderId}")
    public OrderRecord get(@PathVariable String orderId) {
        return orders.get(orderId);
    }

    /** Capture payment and move order to PAID. */
    @PostMapping("/orders/{orderId}/pay")
    public OrderRecord pay(@PathVariable String orderId) {
        return orders.pay(orderId);
    }

    /** Ship + notify; move order to SHIPPED. */
    @PostMapping("/orders/{orderId}/ship")
    public OrderRecord ship(@PathVariable String orderId) {
        return orders.ship(orderId);
    }

    @GetMapping("/orders/{orderId}/timeline")
    public List<Map<String, Object>> timeline(@PathVariable String orderId) {
        return orders.timeline(orderId);
    }

    @GetMapping("/orders")
    public List<OrderRecord> list() {
        return orders.listAll();
    }
}
