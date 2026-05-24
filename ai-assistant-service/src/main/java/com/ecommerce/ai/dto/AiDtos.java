package com.ecommerce.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AiDtos {

    // ─── Chat Request/Response ───────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChatRequest {
        @NotBlank(message = "Message cannot be blank")
        private String message;

        private String sessionId;

        @NotBlank(message = "User ID is required")
        private String userId;

        private String context;           // e.g. current product page, cart contents
        private List<String> productIds;  // products currently viewed
        private Map<String, Object> userPreferences;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChatResponse {
        private String sessionId;
        private String messageId;
        private String response;
        private String model;
        private Long responseTimeMs;
        private Integer tokenCount;
        private List<ProductSuggestion> suggestedProducts;
        private LocalDateTime timestamp;
    }

    // ─── Product Recommendation ──────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecommendationRequest {
        @NotBlank
        private String userId;
        private List<String> recentlyViewedProductIds;
        private List<String> purchasedProductIds;
        private String currentProductId;
        private String category;
        private BigDecimal maxBudget;
        private Integer limit;
        private String recommendationType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecommendationResponse {
        private String userId;
        private List<ProductSuggestion> recommendations;
        private String reasoning;
        private LocalDateTime generatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductSuggestion {
        private String productId;
        private String productName;
        private BigDecimal price;
        private BigDecimal discountedPrice;
        private Double relevanceScore;
        private String reason;
        private String imageUrl;
        private String category;
        private Double rating;
    }

    // ─── Semantic Search ─────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SemanticSearchRequest {
        @NotBlank
        private String query;
        private String userId;
        private Integer topK;
        private BigDecimal minPrice;
        private BigDecimal maxPrice;
        private String category;
        private Double minRating;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SemanticSearchResponse {
        private String query;
        private List<ProductSuggestion> results;
        private Integer totalFound;
        private String aiInsight;
        private Long searchTimeMs;
    }

    // ─── Sentiment Analysis ──────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SentimentRequest {
        @NotBlank
        private String reviewText;
        private String productId;
        private String reviewId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SentimentResponse {
        private String reviewId;
        private String productId;
        private String sentiment;       // POSITIVE, NEGATIVE, NEUTRAL
        private Double score;
        @JsonProperty("key_aspects")
        private List<String> keyAspects;
        private String summary;
    }

    // ─── Product Description Generator ───────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductDescriptionRequest {
        @NotBlank
        private String productName;
        private String category;
        private List<String> features;
        private Map<String, String> specifications;
        private String targetAudience;
        private String tone;            // professional, casual, exciting
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductDescriptionResponse {
        private String shortDescription;
        private String longDescription;
        private List<String> bulletPoints;
        private List<String> seoKeywords;
        private String metaDescription;
    }

    // ─── Price Intelligence ───────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PriceIntelligenceRequest {
        @NotBlank
        private String productId;
        private String productName;
        private String category;
        private BigDecimal currentPrice;
        private List<CompetitorPrice> competitorPrices;
        private Map<String, Object> marketData;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CompetitorPrice {
        private String competitorName;
        private BigDecimal price;
        private String url;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PriceIntelligenceResponse {
        private String productId;
        private BigDecimal recommendedPrice;
        private String pricingStrategy;
        private String reasoning;
        private Double competitivenessScore;
        private List<String> insights;
    }

    // ─── Cart Analysis ────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CartAnalysisRequest {
        @NotNull
        private String userId;
        private List<CartItem> cartItems;
        private BigDecimal cartTotal;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CartItem {
        private String productId;
        private String productName;
        private Integer quantity;
        private BigDecimal price;
        private String category;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CartAnalysisResponse {
        private List<ProductSuggestion> upsellSuggestions;
        private List<ProductSuggestion> crossSellSuggestions;
        private String savingsInsight;
        private List<String> abandonmentRiskFactors;
        private String personalizedMessage;
    }

    // ─── Chat Session ─────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChatSessionDto {
        private UUID id;
        private String userId;
        private String sessionName;
        private String sessionType;
        private Boolean isActive;
        private Integer messageCount;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }
}
