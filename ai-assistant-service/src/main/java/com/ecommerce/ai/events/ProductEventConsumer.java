package com.ecommerce.ai.events;

import com.ecommerce.ai.service.AiRecommendationService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class ProductEventConsumer {

    private final AiRecommendationService recommendationService;
    private final ObjectMapper objectMapper;

    /**
     * Listen for new/updated products and index them in the vector store
     */
    @KafkaListener(
        topics = {"product.created", "product.updated"},
        groupId = "ai-service-product-group"
    )
    public void onProductEvent(
            @Payload String payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        try {
            Map<String, Object> product = objectMapper.readValue(payload, new TypeReference<>() {});
            log.info("Received product event [{}] for product: {}", topic, product.get("id"));
            recommendationService.indexProduct(product);
        } catch (Exception e) {
            log.error("Failed to process product event: {}", e.getMessage(), e);
        }
    }

    /**
     * Listen for order completion events to update recommendation models
     */
    @KafkaListener(topics = "order.completed", groupId = "ai-service-order-group")
    public void onOrderCompleted(@Payload String payload) {
        try {
            Map<String, Object> order = objectMapper.readValue(payload, new TypeReference<>() {});
            String userId = (String) order.get("userId");
            log.info("Order completed for user: {} — updating AI recommendation context", userId);
            // Could trigger recommendation cache invalidation or model fine-tuning signals
        } catch (Exception e) {
            log.error("Failed to process order event: {}", e.getMessage(), e);
        }
    }
}
