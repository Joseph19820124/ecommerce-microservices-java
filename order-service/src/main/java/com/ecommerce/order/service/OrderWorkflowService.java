package com.ecommerce.order.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.ecommerce.order.domain.OrderRecord;
import com.ecommerce.order.domain.OrderRecord.OrderLine;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderWorkflowService {

    private final RestClient cartClient;
    private final RestClient inventoryClient;
    private final RestClient paymentClient;
    private final RestClient shippingClient;
    private final RestClient notificationClient;

    private final Map<String, OrderRecord> orders = new ConcurrentHashMap<>();

    public OrderWorkflowService(
        @Qualifier("orderCart") RestClient cartClient,
        @Qualifier("orderInventory") RestClient inventoryClient,
        @Qualifier("orderPayment") RestClient paymentClient,
        @Qualifier("orderShipping") RestClient shippingClient,
        @Qualifier("orderNotification") RestClient notificationClient
    ) {
        this.cartClient = cartClient;
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
        this.shippingClient = shippingClient;
        this.notificationClient = notificationClient;
    }

    @SuppressWarnings("unchecked")
    public OrderRecord createFromCart(String cartId, String customerId) {
        Map<String, Object> cart = fetchCart(cartId);
        List<OrderLine> lines = parseLines(cart);
        BigDecimal total = extractTotal(cart, lines);

        String orderId = UUID.randomUUID().toString();
        var reserveBody = Map.of(
            "orderId", orderId,
            "lines", lines.stream().map(l -> Map.of("sku", l.sku(), "quantity", l.quantity())).toList()
        );
        try {
            inventoryClient.post()
                .uri("/api/v1/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .body(reserveBody)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 409) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "inventory: " + e.getResponseBodyAsString());
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "inventory-service: " + e.getMessage());
        }

        OrderRecord order = new OrderRecord(orderId, cartId, customerId, "CREATED", total, lines);
        orders.put(orderId, order);
        return order;
    }

    public OrderRecord pay(String orderId) {
        OrderRecord o = require(orderId);
        if (!"CREATED".equals(o.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "order not payable in state " + o.status());
        }
        var body = Map.of(
            "orderId", orderId,
            "amount", o.total(),
            "currency", "USD"
        );
        try {
            paymentClient.post()
                .uri("/api/v1/charges")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "payment-service: " + e.getMessage());
        }
        OrderRecord paid = withStatus(o, "PAID");
        orders.put(orderId, paid);
        return paid;
    }

    public OrderRecord ship(String orderId) {
        OrderRecord o = require(orderId);
        if (!"PAID".equals(o.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "order not shippable in state " + o.status());
        }
        var shipBody = Map.of("orderId", orderId, "address", "demo-warehouse");
        try {
            shippingClient.post()
                .uri("/api/v1/shipments")
                .contentType(MediaType.APPLICATION_JSON)
                .body(shipBody)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "shipping-service: " + e.getMessage());
        }
        var notifyBody = Map.of(
            "type", "ORDER_SHIPPED",
            "orderId", orderId,
            "message", "Your order has shipped."
        );
        try {
            notificationClient.post()
                .uri("/api/v1/events")
                .contentType(MediaType.APPLICATION_JSON)
                .body(notifyBody)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "notification-service: " + e.getMessage());
        }
        OrderRecord shipped = withStatus(o, "SHIPPED");
        orders.put(orderId, shipped);
        return shipped;
    }

    public OrderRecord get(String orderId) {
        return require(orderId);
    }

    private OrderRecord require(String orderId) {
        OrderRecord o = orders.get(orderId);
        if (o == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "order not found");
        }
        return o;
    }

    private static OrderRecord withStatus(OrderRecord o, String status) {
        return new OrderRecord(o.orderId(), o.cartId(), o.customerId(), status, o.total(), o.lines());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchCart(String cartId) {
        try {
            Map<String, Object> body = cartClient.get()
                .uri("/api/v1/carts/{cartId}", cartId)
                .retrieve()
                .body(Map.class);
            if (body == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "empty cart response");
            }
            return body;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cart not found");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "cart-service: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static List<OrderLine> parseLines(Map<String, Object> cart) {
        Object raw = cart.get("lines");
        if (!(raw instanceof List<?> list) || list.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cart has no lines");
        }
        List<OrderLine> out = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            String sku = String.valueOf(m.get("sku"));
            int qty = ((Number) m.get("quantity")).intValue();
            BigDecimal unit = new BigDecimal(m.get("unitPrice").toString());
            out.add(new OrderLine(sku, qty, unit));
        }
        return out;
    }

    private static BigDecimal extractTotal(Map<String, Object> cart, List<OrderLine> lines) {
        Object sub = cart.get("subtotal");
        if (sub != null) {
            return new BigDecimal(sub.toString());
        }
        BigDecimal t = BigDecimal.ZERO;
        for (OrderLine l : lines) {
            t = t.add(l.unitPrice().multiply(BigDecimal.valueOf(l.quantity())));
        }
        return t;
    }

    /** For tests / ops: list recent orders (stable order not guaranteed). */
    public List<OrderRecord> listAll() {
        return List.copyOf(new ArrayList<>(orders.values()));
    }

    /** Simple timeline for one order (synthetic audit). */
    public List<Map<String, Object>> timeline(String orderId) {
        OrderRecord o = require(orderId);
        List<Map<String, Object>> steps = new ArrayList<>();
        steps.add(new LinkedHashMap<>(Map.of("step", "ORDER_CREATED", "status", "CREATED")));
        if ("PAID".equals(o.status()) || "SHIPPED".equals(o.status())) {
            steps.add(new LinkedHashMap<>(Map.of("step", "PAYMENT_CAPTURED", "status", "PAID")));
        }
        if ("SHIPPED".equals(o.status())) {
            steps.add(new LinkedHashMap<>(Map.of("step", "FULFILLMENT_SHIPPED", "status", "SHIPPED")));
        }
        return steps;
    }
}
