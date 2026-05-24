package com.ecommerce.payment.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class PaymentDtos {

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PaymentRequest {
        @NotBlank private String orderId;
        @NotBlank private String userId;
        @NotNull  @DecimalMin("0.01") private BigDecimal amount;
        private String currency;
        @NotBlank private String paymentMethod;
        private String cardToken;
        private String upiId;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PaymentResponse {
        private UUID id;
        private String orderId;
        private String userId;
        private BigDecimal amount;
        private String currency;
        private String status;
        private String paymentMethod;
        private String transactionId;
        private String failureReason;
        private BigDecimal refundAmount;
        private LocalDateTime refundedAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RefundRequest {
        @NotBlank private String paymentId;
        private BigDecimal amount;  // null = full refund
        private String reason;
    }
}
