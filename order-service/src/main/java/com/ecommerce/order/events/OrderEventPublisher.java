package com.ecommerce.order.events;

import com.ecommerce.order.model.Order;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component @Slf4j @RequiredArgsConstructor
public class OrderEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishOrderCreated(Order order)        { publish("order.created", order); }
    public void publishOrderStatusChanged(Order order)  { publish("order.status.changed", order); }
    public void publishOrderCancelled(Order order)      { publish("order.cancelled", order); }

    private void publish(String topic, Order order) {
        try {
            Map<String, Object> event = Map.of(
                "orderId",     order.getId().toString(),
                "orderNumber", order.getOrderNumber(),
                "userId",      order.getUserId(),
                "status",      order.getStatus().name(),
                "totalAmount", order.getTotalAmount(),
                "itemCount",   order.getItems().size()
            );
            kafkaTemplate.send(topic, order.getId().toString(),
                objectMapper.writeValueAsString(event));
            log.debug("Published [{}] for order: {}", topic, order.getOrderNumber());
        } catch (Exception e) {
            log.error("Failed to publish order event: {}", e.getMessage());
        }
    }
}
