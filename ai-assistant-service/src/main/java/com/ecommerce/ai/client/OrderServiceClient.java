package com.ecommerce.ai.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(name = "order-service", fallback = OrderServiceClientFallback.class)
public interface OrderServiceClient {

    @GetMapping("/api/v1/orders/user/{userId}")
    List<Map<String, Object>> getOrdersByUserId(@PathVariable String userId);

    @GetMapping("/api/v1/orders/{orderId}")
    Map<String, Object> getOrderById(@PathVariable String orderId);

    @GetMapping("/api/v1/orders/user/{userId}/history")
    List<Map<String, Object>> getOrderHistory(
        @PathVariable String userId,
        @RequestParam(defaultValue = "10") int limit);
}
