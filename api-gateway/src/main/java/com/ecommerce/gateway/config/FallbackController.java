package com.ecommerce.gateway.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/user")
    public Mono<ResponseEntity<Map<String, Object>>> userFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(fallback("User Service", "USER_SERVICE_UNAVAILABLE")));
    }

    @GetMapping("/product")
    public Mono<ResponseEntity<Map<String, Object>>> productFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(fallback("Product Service", "PRODUCT_SERVICE_UNAVAILABLE")));
    }

    @GetMapping("/order")
    public Mono<ResponseEntity<Map<String, Object>>> orderFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(fallback("Order Service", "ORDER_SERVICE_UNAVAILABLE")));
    }

    @GetMapping("/ai")
    public Mono<ResponseEntity<Map<String, Object>>> aiFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", 503,
                "error", "AI_SERVICE_UNAVAILABLE",
                "message", "AI Shopping Assistant is temporarily unavailable. " +
                           "Please try again in a moment.",
                "fallback", true
            )));
    }

    private Map<String, Object> fallback(String service, String error) {
        return Map.of(
            "timestamp", LocalDateTime.now().toString(),
            "status", 503,
            "error", error,
            "message", service + " is temporarily unavailable. Please try again shortly.",
            "fallback", true
        );
    }
}
