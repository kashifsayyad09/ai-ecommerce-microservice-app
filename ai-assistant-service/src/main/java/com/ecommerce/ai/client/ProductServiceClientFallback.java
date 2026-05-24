package com.ecommerce.ai.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class ProductServiceClientFallback implements ProductServiceClient {

    @Override
    public Map<String, Object> getProductById(String productId) {
        log.warn("Product service unavailable, returning empty for product: {}", productId);
        return Collections.emptyMap();
    }

    @Override
    public List<Map<String, Object>> getProductsByIds(List<String> ids) {
        log.warn("Product service unavailable, returning empty list");
        return Collections.emptyList();
    }

    @Override
    public List<Map<String, Object>> getProductsByCategory(String category, int page, int size) {
        return Collections.emptyList();
    }

    @Override
    public List<Map<String, Object>> searchProducts(String keyword) {
        return Collections.emptyList();
    }

    @Override
    public List<Map<String, Object>> getTrendingProducts(int limit) {
        return Collections.emptyList();
    }

    @Override
    public List<Map<String, Object>> getSimilarProducts(String productId, int limit) {
        return Collections.emptyList();
    }
}
