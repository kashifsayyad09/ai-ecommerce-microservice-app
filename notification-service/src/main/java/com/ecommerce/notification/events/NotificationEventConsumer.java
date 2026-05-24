package com.ecommerce.notification.events;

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

@Component @Slf4j @RequiredArgsConstructor
public class NotificationEventConsumer {

    private final ObjectMapper objectMapper;
    private final com.ecommerce.notification.service.NotificationService notificationService;

    @KafkaListener(topics = "order.created", groupId = "notification-service-group")
    public void onOrderCreated(@Payload String payload) {
        handle(payload, event -> {
            String userId = (String) event.get("userId");
            String orderNum = (String) event.get("orderNumber");
            notificationService.sendOrderConfirmation(userId, orderNum, event);
        });
    }

    @KafkaListener(topics = "order.status.changed", groupId = "notification-service-group")
    public void onOrderStatusChanged(@Payload String payload) {
        handle(payload, event -> {
            String userId  = (String) event.get("userId");
            String orderNum = (String) event.get("orderNumber");
            String status  = (String) event.get("status");
            notificationService.sendOrderStatusUpdate(userId, orderNum, status);
        });
    }

    @KafkaListener(topics = "payment.completed", groupId = "notification-service-group")
    public void onPaymentCompleted(@Payload String payload) {
        handle(payload, event -> {
            String userId = (String) event.get("userId");
            notificationService.sendPaymentConfirmation(userId, event);
        });
    }

    @KafkaListener(topics = "payment.failed", groupId = "notification-service-group")
    public void onPaymentFailed(@Payload String payload) {
        handle(payload, event -> {
            String userId = (String) event.get("userId");
            notificationService.sendPaymentFailure(userId, event);
        });
    }

    @KafkaListener(topics = "inventory.low_stock", groupId = "notification-service-group")
    public void onLowStock(@Payload String payload) {
        handle(payload, event -> {
            String productId = (String) event.get("productId");
            notificationService.sendLowStockAlert(productId, event);
        });
    }

    private void handle(String payload, java.util.function.Consumer<Map<String, Object>> handler) {
        try {
            Map<String, Object> event = objectMapper.readValue(payload, new TypeReference<>() {});
            handler.accept(event);
        } catch (Exception e) {
            log.error("Failed to process notification event: {}", e.getMessage(), e);
        }
    }
}
