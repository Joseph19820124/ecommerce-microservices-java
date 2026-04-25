package com.ecommerce.order.domain;

import java.math.BigDecimal;
import java.util.List;

public record OrderRecord(
    String orderId,
    String cartId,
    String customerId,
    String status,
    BigDecimal total,
    List<OrderLine> lines
) {
    public record OrderLine(String sku, int quantity, BigDecimal unitPrice) {
    }
}
