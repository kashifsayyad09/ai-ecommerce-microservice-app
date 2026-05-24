package com.ecommerce.notification.service;

import com.ecommerce.notification.model.Notification;
import com.ecommerce.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service @Slf4j @RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Async
    public void sendOrderConfirmation(String userId, String orderNumber,
                                       Map<String, Object> data) {
        String message = String.format(
            "Your order #%s has been placed successfully! Total: $%s",
            orderNumber, data.getOrDefault("totalAmount", "N/A"));
        save(userId, "ORDER_CONFIRMATION", "Order Confirmed: #" + orderNumber, message);
        log.info("[EMAIL/PUSH] Order confirmation sent to user: {}", userId);
    }

    @Async
    public void sendOrderStatusUpdate(String userId, String orderNumber, String status) {
        String message = String.format("Your order #%s status has been updated to: %s",
            orderNumber, status);
        save(userId, "ORDER_STATUS_UPDATE", "Order Update: #" + orderNumber, message);
        log.info("[EMAIL/PUSH] Status update sent to user: {} — {}", userId, status);
    }

    @Async
    public void sendPaymentConfirmation(String userId, Map<String, Object> data) {
        String message = String.format(
            "Payment of $%s confirmed. Transaction ID: %s",
            data.getOrDefault("amount", "N/A"),
            data.getOrDefault("transactionId", "N/A"));
        save(userId, "PAYMENT_CONFIRMATION", "Payment Successful", message);
        log.info("[EMAIL] Payment confirmation sent to user: {}", userId);
    }

    @Async
    public void sendPaymentFailure(String userId, Map<String, Object> data) {
        String message = String.format(
            "Your payment of $%s for order %s has failed. Please try again.",
            data.getOrDefault("amount", "N/A"),
            data.getOrDefault("orderId", "N/A"));
        save(userId, "PAYMENT_FAILED", "Payment Failed", message);
        log.warn("[EMAIL] Payment failure notification sent to user: {}", userId);
    }

    @Async
    public void sendLowStockAlert(String productId, Map<String, Object> data) {
        // Admin notification
        String message = String.format(
            "LOW STOCK ALERT: Product %s (SKU: %s) has only %s units remaining.",
            productId,
            data.getOrDefault("sku", "N/A"),
            data.getOrDefault("quantityAvailable", "N/A"));
        save("admin", "LOW_STOCK_ALERT", "Low Stock Alert", message);
        log.warn("[ADMIN ALERT] Low stock for product: {}", productId);
    }

    public void markAsRead(UUID notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setIsRead(true);
            n.setReadAt(LocalDateTime.now());
            notificationRepository.save(n);
        });
    }

    public java.util.List<Notification> getUserNotifications(String userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private void save(String userId, String type, String title, String message) {
        try {
            notificationRepository.save(Notification.builder()
                .userId(userId).type(type)
                .title(title).message(message)
                .isRead(false).build());
        } catch (Exception e) {
            log.error("Failed to save notification: {}", e.getMessage());
        }
    }
}
