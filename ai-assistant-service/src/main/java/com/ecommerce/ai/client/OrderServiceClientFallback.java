package com.ecommerce.ai.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class OrderServiceClientFallback implements OrderServiceClient {

    @Override
    public List<Map<String, Object>> getOrdersByUserId(String userId) {
        log.warn("Order service unavailable for user: {}", userId);
        return Collections.emptyList();
    }

    @Override
    public Map<String, Object> getOrderById(String orderId) {
        log.warn("Order service unavailable for order: {}", orderId);
        return Collections.emptyMap();
    }

    @Override
    public List<Map<String, Object>> getOrderHistory(String userId, int limit) {
        return Collections.emptyList();
    }
}
