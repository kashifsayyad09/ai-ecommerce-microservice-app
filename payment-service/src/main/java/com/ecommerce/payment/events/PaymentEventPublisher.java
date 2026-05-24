package com.ecommerce.payment.events;

import com.ecommerce.payment.model.Payment;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component @Slf4j @RequiredArgsConstructor
public class PaymentEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishPaymentCompleted(Payment p) { publish("payment.completed", p); }
    public void publishPaymentFailed(Payment p)    { publish("payment.failed", p); }
    public void publishPaymentRefunded(Payment p)  { publish("payment.refunded", p); }

    private void publish(String topic, Payment p) {
        try {
            Map<String, Object> event = Map.of(
                "paymentId",     p.getId().toString(),
                "orderId",       p.getOrderId(),
                "userId",        p.getUserId(),
                "amount",        p.getAmount(),
                "status",        p.getStatus().name(),
                "transactionId", p.getTransactionId() != null ? p.getTransactionId() : ""
            );
            kafkaTemplate.send(topic, p.getId().toString(),
                objectMapper.writeValueAsString(event));
        } catch (Exception e) {
            log.error("Failed to publish payment event [{}]: {}", topic, e.getMessage());
        }
    }
}
