package com.ecommerce.product.web;

import java.util.List;
import java.util.Map;

import com.ecommerce.product.catalog.ProductCatalog;
import com.ecommerce.product.catalog.ProductView;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ProductController {

    private final ProductCatalog catalog;

    public ProductController(ProductCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "product-service", "status", "ok");
    }

    /** Browse catalog (e-commerce browse step). */
    @GetMapping("/products")
    public List<ProductView> products() {
        return catalog.listAll();
    }

    @GetMapping("/products/{sku}")
    public ResponseEntity<ProductView> product(@PathVariable String sku) {
        return catalog.find(sku).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
