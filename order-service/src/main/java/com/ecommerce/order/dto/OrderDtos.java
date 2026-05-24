package com.ecommerce.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class OrderDtos {

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateOrderRequest {
        @NotBlank private String userId;
        @NotEmpty  private List<OrderItemRequest> items;
        private String paymentMethod;
        private BigDecimal shippingAmount;
        private BigDecimal discountAmount;
        private String currency;
        private String notes;
        // Shipping address
        private String shippingName;
        private String shippingAddress1;
        private String shippingAddress2;
        private String shippingCity;
        private String shippingState;
        private String shippingZip;
        private String shippingCountry;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class OrderItemRequest {
        @NotBlank private String productId;
        @NotBlank private String productName;
        private String sku;
        private Integer quantity;
        private BigDecimal unitPrice;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class OrderResponse {
        private UUID id;
        private String orderNumber;
        private String userId;
        private String status;
        private BigDecimal subtotal;
        private BigDecimal discountAmount;
        private BigDecimal shippingAmount;
        private BigDecimal taxAmount;
        private BigDecimal totalAmount;
        private String currency;
        private String paymentMethod;
        private String trackingNumber;
        private LocalDateTime estimatedDelivery;
        private List<OrderItemResponse> items;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class OrderItemResponse {
        private UUID id;
        private String productId;
        private String productName;
        private String sku;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalPrice;
    }
}
