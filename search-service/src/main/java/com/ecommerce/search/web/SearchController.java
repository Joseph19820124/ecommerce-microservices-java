package com.ecommerce.search.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/v1")
public class SearchController {

    private final RestClient productClient;

    public SearchController(@Qualifier("searchProduct") RestClient productClient) {
        this.productClient = productClient;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "search-service", "status", "ok");
    }

    /** Search over product catalog (delegates to product-service). */
    @GetMapping("/search")
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> search(@RequestParam(name = "q", defaultValue = "") String q) {
        List<Map<String, Object>> all = productClient.get()
            .uri("/api/v1/products")
            .retrieve()
            .body(List.class);
        if (all == null) {
            return List.of();
        }
        if (q.isBlank()) {
            return all;
        }
        String needle = q.toLowerCase(Locale.ROOT);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> p : all) {
            String name = String.valueOf(p.getOrDefault("name", ""));
            String sku = String.valueOf(p.getOrDefault("sku", ""));
            if (name.toLowerCase(Locale.ROOT).contains(needle) || sku.toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(p);
            }
        }
        return out;
    }
}
