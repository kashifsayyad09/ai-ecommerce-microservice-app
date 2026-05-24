package com.ecommerce.inventory.events;

import com.ecommerce.inventory.model.Inventory;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component @Slf4j @RequiredArgsConstructor
public class InventoryEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishLowStock(Inventory inv) {
        publish("inventory.low_stock", inv, "LOW_STOCK");
    }

    public void publishStockRestored(Inventory inv) {
        publish("inventory.stock_restored", inv, "STOCK_RESTORED");
    }

    private void publish(String topic, Inventory inv, String eventType) {
        try {
            Map<String, Object> event = Map.of(
                "productId",          inv.getProductId(),
                "sku",                inv.getSku(),
                "quantityAvailable",  inv.getQuantityAvailable(),
                "status",             inv.getStatus().name(),
                "eventType",          eventType
            );
            kafkaTemplate.send(topic, inv.getProductId(), objectMapper.writeValueAsString(event));
        } catch (Exception e) {
            log.error("Failed to publish inventory event: {}", e.getMessage());
        }
    }
}
