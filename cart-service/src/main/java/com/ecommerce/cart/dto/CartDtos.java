package com.ecommerce.cart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class CartDtos {

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AddItemRequest {
        @NotBlank private String productId;
        @NotBlank private String productName;
        private String productImage;
        private String sku;
        @NotNull private Integer quantity;
        @NotNull private BigDecimal price;
        private BigDecimal originalPrice;
        private String category;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CartResponse {
        private String userId;
        private List<CartItemResponse> items;
        private BigDecimal subtotal;
        private BigDecimal discountAmount;
        private BigDecimal totalAmount;
        private String couponCode;
        private Integer totalItems;
        private String currency;
        private LocalDateTime updatedAt;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CartItemResponse {
        private String productId;
        private String productName;
        private String productImage;
        private String sku;
        private Integer quantity;
        private BigDecimal price;
        private BigDecimal originalPrice;
        private BigDecimal subtotal;
        private String category;
    }
}
