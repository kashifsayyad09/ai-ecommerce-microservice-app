package com.ecommerce.product.events;

import com.ecommerce.product.model.Product;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class ProductEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishProductCreated(Product product) {
        publish("product.created", product);
    }

    public void publishProductUpdated(Product product) {
        publish("product.updated", product);
    }

    public void publishProductDeleted(String productId) {
        try {
            String payload = objectMapper.writeValueAsString(Map.of("id", productId, "deleted", true));
            kafkaTemplate.send("product.deleted", productId, payload);
        } catch (Exception e) {
            log.error("Failed to publish product deleted event", e);
        }
    }

    private void publish(String topic, Product product) {
        try {
            Map<String, Object> event = Map.of(
                "id",          product.getId().toString(),
                "name",        product.getName(),
                "description", product.getDescription() != null ? product.getDescription() : "",
                "category",    product.getCategory(),
                "brand",       product.getBrand() != null ? product.getBrand() : "",
                "price",       product.getPrice(),
                "rating",      product.getRating(),
                "imageUrl",    product.getImageUrl() != null ? product.getImageUrl() : "",
                "tags",        product.getTags(),
                "status",      product.getStatus().name()
            );
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, product.getId().toString(), payload);
            log.debug("Published [{}] for product: {}", topic, product.getId());
        } catch (Exception e) {
            log.error("Failed to publish product event to topic {}: {}", topic, e.getMessage());
        }
    }
}
