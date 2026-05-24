package com.ecommerce.order.service;

import com.ecommerce.order.dto.OrderDtos.*;
import com.ecommerce.order.events.OrderEventPublisher;
import com.ecommerce.order.exception.OrderNotFoundException;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderItem;
import com.ecommerce.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service @Slf4j @RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderEventPublisher eventPublisher;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest req) {
        String orderNumber = "ORD-" + System.currentTimeMillis();

        Order order = Order.builder()
            .orderNumber(orderNumber)
            .userId(req.getUserId())
            .currency(req.getCurrency() != null ? req.getCurrency() : "USD")
            .paymentMethod(req.getPaymentMethod())
            .notes(req.getNotes())
            .shippingName(req.getShippingName())
            .shippingAddress1(req.getShippingAddress1())
            .shippingAddress2(req.getShippingAddress2())
            .shippingCity(req.getShippingCity())
            .shippingState(req.getShippingState())
            .shippingZip(req.getShippingZip())
            .shippingCountry(req.getShippingCountry())
            .build();

        // Build items
        List<OrderItem> items = req.getItems().stream().map(i -> {
            BigDecimal total = i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
            return OrderItem.builder()
                .order(order).productId(i.getProductId())
                .productName(i.getProductName()).sku(i.getSku())
                .quantity(i.getQuantity()).unitPrice(i.getUnitPrice())
                .totalPrice(total).build();
        }).collect(Collectors.toList());

        order.setItems(items);

        // Calculate totals
        BigDecimal subtotal = items.stream()
            .map(OrderItem::getTotalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal shipping = req.getShippingAmount() != null ? req.getShippingAmount() : BigDecimal.ZERO;
        BigDecimal tax = subtotal.multiply(new BigDecimal("0.08")); // 8% tax
        BigDecimal discount = req.getDiscountAmount() != null ? req.getDiscountAmount() : BigDecimal.ZERO;
        BigDecimal total = subtotal.add(shipping).add(tax).subtract(discount);

        order.setSubtotal(subtotal);
        order.setShippingAmount(shipping);
        order.setTaxAmount(tax);
        order.setDiscountAmount(discount);
        order.setTotalAmount(total);
        order.setEstimatedDelivery(LocalDateTime.now().plusDays(5));

        Order saved = orderRepository.save(order);
        log.info("Order created: {} for user: {}", saved.getOrderNumber(), saved.getUserId());

        eventPublisher.publishOrderCreated(saved);

        return toResponse(saved);
    }

    public OrderResponse getOrderById(UUID id) {
        return toResponse(findById(id));
    }

    public List<OrderResponse> getOrdersByUserId(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<OrderResponse> getOrderHistory(String userId, int limit) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().limit(limit).map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse updateOrderStatus(UUID id, String status) {
        Order order = findById(id);
        order.setStatus(Order.OrderStatus.valueOf(status));
        Order updated = orderRepository.save(order);
        eventPublisher.publishOrderStatusChanged(updated);
        log.info("Order {} status updated to {}", id, status);
        return toResponse(updated);
    }

    @Transactional
    public OrderResponse cancelOrder(UUID id, String userId) {
        Order order = orderRepository.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new OrderNotFoundException("Order not found: " + id));
        if (order.getStatus() == Order.OrderStatus.SHIPPED ||
            order.getStatus() == Order.OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel a shipped or delivered order");
        }
        order.setStatus(Order.OrderStatus.CANCELLED);
        Order updated = orderRepository.save(order);
        eventPublisher.publishOrderCancelled(updated);
        return toResponse(updated);
    }

    private Order findById(UUID id) {
        return orderRepository.findById(id)
            .orElseThrow(() -> new OrderNotFoundException("Order not found: " + id));
    }

    private OrderResponse toResponse(Order o) {
        return OrderResponse.builder()
            .id(o.getId()).orderNumber(o.getOrderNumber())
            .userId(o.getUserId()).status(o.getStatus().name())
            .subtotal(o.getSubtotal()).discountAmount(o.getDiscountAmount())
            .shippingAmount(o.getShippingAmount()).taxAmount(o.getTaxAmount())
            .totalAmount(o.getTotalAmount()).currency(o.getCurrency())
            .paymentMethod(o.getPaymentMethod())
            .trackingNumber(o.getTrackingNumber())
            .estimatedDelivery(o.getEstimatedDelivery())
            .items(o.getItems().stream().map(i -> OrderItemResponse.builder()
                .id(i.getId()).productId(i.getProductId())
                .productName(i.getProductName()).sku(i.getSku())
                .quantity(i.getQuantity()).unitPrice(i.getUnitPrice())
                .totalPrice(i.getTotalPrice()).build()).collect(Collectors.toList()))
            .createdAt(o.getCreatedAt()).updatedAt(o.getUpdatedAt())
            .build();
    }
}
