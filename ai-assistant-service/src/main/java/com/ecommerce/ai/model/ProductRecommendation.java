package com.ecommerce.ai.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ai_product_recommendations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "product_name")
    private String productName;

    @Column(name = "relevance_score", precision = 5, scale = 4)
    private BigDecimal relevanceScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommendation_type")
    private RecommendationType recommendationType;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "session_id")
    private String sessionId;

    @Column(name = "is_clicked")
    @Builder.Default
    private Boolean isClicked = false;

    @Column(name = "is_purchased")
    @Builder.Default
    private Boolean isPurchased = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum RecommendationType {
        SIMILAR_PRODUCTS, FREQUENTLY_BOUGHT_TOGETHER, PERSONALIZED,
        TRENDING, BASED_ON_HISTORY, CROSS_SELL, UP_SELL
    }
}
