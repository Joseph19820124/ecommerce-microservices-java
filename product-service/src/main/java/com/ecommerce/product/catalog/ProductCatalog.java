package com.ecommerce.product.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

@Component
public class ProductCatalog {

    private final Map<String, ProductView> bySku = new ConcurrentHashMap<>();

    public ProductCatalog() {
        seed(new ProductView("DEMO-PHONE", "Demo Phone", new BigDecimal("699.00")));
        seed(new ProductView("DEMO-KEYBOARD", "Demo Keyboard", new BigDecimal("129.50")));
        seed(new ProductView("DEMO-MOUSE", "Demo Mouse", new BigDecimal("49.99")));
    }

    private void seed(ProductView p) {
        bySku.put(p.sku(), p);
    }

    public List<ProductView> listAll() {
        return List.copyOf(bySku.values());
    }

    public Optional<ProductView> find(String sku) {
        return Optional.ofNullable(bySku.get(sku));
    }
}
