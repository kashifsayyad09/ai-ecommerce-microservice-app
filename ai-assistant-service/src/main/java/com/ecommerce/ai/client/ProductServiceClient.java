package com.ecommerce.ai.client;

import com.ecommerce.ai.dto.AiDtos.ProductSuggestion;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(name = "product-service", fallback = ProductServiceClientFallback.class)
public interface ProductServiceClient {

    @GetMapping("/api/v1/products/{productId}")
    Map<String, Object> getProductById(@PathVariable String productId);

    @GetMapping("/api/v1/products/batch")
    List<Map<String, Object>> getProductsByIds(@RequestParam List<String> ids);

    @GetMapping("/api/v1/products/category/{category}")
    List<Map<String, Object>> getProductsByCategory(
        @PathVariable String category,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size);

    @GetMapping("/api/v1/products/search")
    List<Map<String, Object>> searchProducts(@RequestParam String keyword);

    @GetMapping("/api/v1/products/trending")
    List<Map<String, Object>> getTrendingProducts(@RequestParam(defaultValue = "10") int limit);

    @GetMapping("/api/v1/products/{productId}/similar")
    List<Map<String, Object>> getSimilarProducts(
        @PathVariable String productId,
        @RequestParam(defaultValue = "5") int limit);
}
