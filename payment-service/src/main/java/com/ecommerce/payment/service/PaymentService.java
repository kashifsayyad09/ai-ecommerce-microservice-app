package com.ecommerce.payment.service;

import com.ecommerce.payment.dto.PaymentDtos.*;
import com.ecommerce.payment.events.PaymentEventPublisher;
import com.ecommerce.payment.model.Payment;
import com.ecommerce.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service @Slf4j @RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventPublisher eventPublisher;

    @Transactional
    public PaymentResponse initiatePayment(PaymentRequest req) {
        Payment payment = Payment.builder()
            .orderId(req.getOrderId())
            .userId(req.getUserId())
            .amount(req.getAmount())
            .currency(req.getCurrency() != null ? req.getCurrency() : "USD")
            .paymentMethod(Payment.PaymentMethod.valueOf(req.getPaymentMethod()))
            .status(Payment.PaymentStatus.PROCESSING)
            .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Payment initiated: {} for order: {}", saved.getId(), req.getOrderId());

        // Simulate payment gateway call
        boolean success = simulateGatewayCall(req);

        if (success) {
            saved.setStatus(Payment.PaymentStatus.COMPLETED);
            saved.setTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            saved.setGatewayResponse("{\"code\":\"00\",\"message\":\"Approved\"}");
            eventPublisher.publishPaymentCompleted(saved);
            log.info("Payment completed: {}", saved.getTransactionId());
        } else {
            saved.setStatus(Payment.PaymentStatus.FAILED);
            saved.setFailureReason("Insufficient funds");
            eventPublisher.publishPaymentFailed(saved);
            log.warn("Payment failed for order: {}", req.getOrderId());
        }

        return toResponse(paymentRepository.save(saved));
    }

    @Transactional
    public PaymentResponse processRefund(String paymentId, BigDecimal amount) {
        Payment payment = paymentRepository.findById(UUID.fromString(paymentId))
            .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be refunded");
        }

        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        payment.setRefundAmount(amount != null ? amount : payment.getAmount());
        payment.setRefundedAt(LocalDateTime.now());

        Payment updated = paymentRepository.save(payment);
        eventPublisher.publishPaymentRefunded(updated);
        log.info("Refund processed for payment: {}", paymentId);

        return toResponse(updated);
    }

    public PaymentResponse getPayment(UUID id) {
        return toResponse(paymentRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Payment not found: " + id)));
    }

    public List<PaymentResponse> getPaymentsByUserId(String userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<PaymentResponse> getPaymentsByOrderId(String orderId) {
        return paymentRepository.findByOrderId(orderId)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Simulated payment gateway — replace with real Stripe/Razorpay/PayPal SDK */
    private boolean simulateGatewayCall(PaymentRequest req) {
        // Simulate 95% success rate
        return Math.random() > 0.05;
    }

    private PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
            .id(p.getId()).orderId(p.getOrderId()).userId(p.getUserId())
            .amount(p.getAmount()).currency(p.getCurrency())
            .status(p.getStatus().name())
            .paymentMethod(p.getPaymentMethod().name())
            .transactionId(p.getTransactionId())
            .failureReason(p.getFailureReason())
            .refundAmount(p.getRefundAmount()).refundedAt(p.getRefundedAt())
            .createdAt(p.getCreatedAt()).updatedAt(p.getUpdatedAt())
            .build();
    }
}
