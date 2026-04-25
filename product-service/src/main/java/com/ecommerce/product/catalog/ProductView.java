package com.ecommerce.product.catalog;

import java.math.BigDecimal;

public record ProductView(String sku, String name, BigDecimal unitPrice) {
}
