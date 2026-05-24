package com.ecommerce.cart.service;

import com.ecommerce.cart.dto.CartDtos.*;
import com.ecommerce.cart.model.Cart;
import com.ecommerce.cart.repository.CartRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Optional;

@Service @Slf4j @RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;

    public CartResponse getCart(String userId) {
        Cart cart = cartRepository.findById(userId)
            .orElseGet(() -> createEmptyCart(userId));
        return toResponse(cart);
    }

    public CartResponse addItem(String userId, AddItemRequest req) {
        Cart cart = cartRepository.findById(userId)
            .orElseGet(() -> createEmptyCart(userId));

        // If item already in cart, increment quantity
        Optional<Cart.CartItem> existing = cart.getItems().stream()
            .filter(i -> i.getProductId().equals(req.getProductId())).findFirst();

        if (existing.isPresent()) {
            existing.get().setQuantity(existing.get().getQuantity() + req.getQuantity());
        } else {
            cart.getItems().add(Cart.CartItem.builder()
                .productId(req.getProductId())
                .productName(req.getProductName())
                .productImage(req.getProductImage())
                .sku(req.getSku())
                .quantity(req.getQuantity())
                .price(req.getPrice())
                .originalPrice(req.getOriginalPrice() != null ? req.getOriginalPrice() : req.getPrice())
                .category(req.getCategory())
                .build());
        }

        cart.recalculate();
        return toResponse(cartRepository.save(cart));
    }

    public CartResponse updateItemQuantity(String userId, String productId, int quantity) {
        Cart cart = getCartOrThrow(userId);
        if (quantity <= 0) {
            cart.getItems().removeIf(i -> i.getProductId().equals(productId));
        } else {
            cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .ifPresent(i -> i.setQuantity(quantity));
        }
        cart.recalculate();
        return toResponse(cartRepository.save(cart));
    }

    public CartResponse removeItem(String userId, String productId) {
        Cart cart = getCartOrThrow(userId);
        cart.getItems().removeIf(i -> i.getProductId().equals(productId));
        cart.recalculate();
        return toResponse(cartRepository.save(cart));
    }

    public CartResponse applyCoupon(String userId, String couponCode) {
        Cart cart = getCartOrThrow(userId);
        // Simple 10% discount for demo; real impl would call a coupon service
        cart.setCouponCode(couponCode);
        cart.setDiscountAmount(cart.getSubtotal().multiply(new BigDecimal("0.10")));
        cart.setUpdatedAt(LocalDateTime.now());
        return toResponse(cartRepository.save(cart));
    }

    public void clearCart(String userId) {
        cartRepository.deleteById(userId);
        log.info("Cart cleared for user: {}", userId);
    }

    private Cart getCartOrThrow(String userId) {
        return cartRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Cart not found for user: " + userId));
    }

    private Cart createEmptyCart(String userId) {
        return Cart.builder()
            .userId(userId)
            .items(new ArrayList<>())
            .subtotal(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO)
            .currency("USD")
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
    }

    private CartResponse toResponse(Cart cart) {
        BigDecimal discount = cart.getDiscountAmount() != null
            ? cart.getDiscountAmount() : BigDecimal.ZERO;
        BigDecimal total = cart.getSubtotal() != null
            ? cart.getSubtotal().subtract(discount) : BigDecimal.ZERO;

        return CartResponse.builder()
            .userId(cart.getUserId())
            .items(cart.getItems().stream().map(i -> CartItemResponse.builder()
                .productId(i.getProductId())
                .productName(i.getProductName())
                .productImage(i.getProductImage())
                .sku(i.getSku())
                .quantity(i.getQuantity())
                .price(i.getPrice())
                .originalPrice(i.getOriginalPrice())
                .subtotal(i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .category(i.getCategory())
                .build()).toList())
            .subtotal(cart.getSubtotal())
            .discountAmount(discount)
            .totalAmount(total)
            .couponCode(cart.getCouponCode())
            .totalItems(cart.getTotalItems())
            .currency(cart.getCurrency())
            .updatedAt(cart.getUpdatedAt())
            .build();
    }
}
