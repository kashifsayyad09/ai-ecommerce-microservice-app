package com.ecommerce.cart.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RedisHash("cart")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Cart implements Serializable {

    @Id
    private String userId;

    @Builder.Default
    private List<CartItem> items = new ArrayList<>();

    private BigDecimal subtotal;
    private String currency;
    private String couponCode;
    private BigDecimal discountAmount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TimeToLive
    @Builder.Default
    private Long ttl = 86400L; // 24 hours

    public void recalculate() {
        this.subtotal = items.stream()
            .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.updatedAt = LocalDateTime.now();
    }

    public int getTotalItems() {
        return items.stream().mapToInt(CartItem::getQuantity).sum();
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CartItem implements Serializable {
        private String productId;
        private String productName;
        private String productImage;
        private String sku;
        private Integer quantity;
        private BigDecimal price;
        private BigDecimal originalPrice;
        private String category;
    }
}
