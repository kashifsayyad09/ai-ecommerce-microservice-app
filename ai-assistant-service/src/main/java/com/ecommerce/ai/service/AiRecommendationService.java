package com.ecommerce.ai.service;

import com.ecommerce.ai.client.ProductServiceClient;
import com.ecommerce.ai.dto.AiDtos.*;
import com.ecommerce.ai.model.ProductRecommendation;
import com.ecommerce.ai.repository.ProductRecommendationRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiRecommendationService {

    @Qualifier("recommendationChatClient")
    private final ChatClient recommendationChatClient;

    private final VectorStore vectorStore;
    private final ProductServiceClient productServiceClient;
    private final ProductRecommendationRepository recommendationRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "groq:reco:";
    private static final Duration CACHE_TTL   = Duration.ofMinutes(20);

    // ─── Personalized recommendations ────────────────────────────────────────

    /**
     * Generate personalized product recommendations using Groq's Llama3-70B.
     * Results are cached in Redis to minimize API calls (Groq free-tier: 30 rpm).
     */
    public RecommendationResponse generateRecommendations(RecommendationRequest request) {
        String cacheKey = CACHE_PREFIX + request.getUserId() + ":"
                          + Objects.toString(request.getCurrentProductId(), "none");

        // Cache hit
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("[Groq] Returning cached recommendations for user: {}",
                      request.getUserId());
            return objectMapper.convertValue(cached, RecommendationResponse.class);
        }

        String prompt = buildRecommendationPrompt(request);
        log.info("[Groq] Generating recommendations for user: {} (model: llama3-70b-8192)",
                 request.getUserId());

        String raw = recommendationChatClient
            .prompt()
            .user(prompt)
            .call()
            .content();

        List<ProductSuggestion> suggestions = parseAndEnrichSuggestions(raw, request);
        persistRecommendations(request.getUserId(), suggestions,
                               ProductRecommendation.RecommendationType.PERSONALIZED);

        RecommendationResponse response = RecommendationResponse.builder()
            .userId(request.getUserId())
            .recommendations(suggestions)
            .reasoning(extractLeadText(raw))
            .generatedAt(LocalDateTime.now())
            .build();

        redisTemplate.opsForValue().set(cacheKey, response, CACHE_TTL);
        return response;
    }

    // ─── Semantic / vector search ─────────────────────────────────────────────

    /**
     * Semantic product search using pgvector embeddings + optional Groq insight.
     * Products are embedded at index time (via Kafka → indexProduct).
     */
    public SemanticSearchResponse semanticSearch(SemanticSearchRequest request) {
        long start = System.currentTimeMillis();
        log.info("[VectorStore] Semantic search: '{}'", request.getQuery());

        List<Document> docs = vectorStore.similaritySearch(
            SearchRequest.query(request.getQuery())
                .withTopK(request.getTopK() != null ? request.getTopK() : 10)
                .withSimilarityThreshold(0.55));

        List<ProductSuggestion> results = docs.stream()
            .map(this::docToSuggestion)
            .filter(p -> priceFilter(p, request))
            .collect(Collectors.toList());

        // Ask Groq for a one-sentence search insight (cheap, fast call)
        String insight = generateSearchInsight(request.getQuery(), results);

        return SemanticSearchResponse.builder()
            .query(request.getQuery())
            .results(results)
            .totalFound(results.size())
            .aiInsight(insight)
            .searchTimeMs(System.currentTimeMillis() - start)
            .build();
    }

    // ─── Vector store indexing ────────────────────────────────────────────────

    /**
     * Index a product into the PgVector store so it can be found via semantic search.
     * Called automatically via Kafka when a product is created or updated.
     */
    public void indexProduct(Map<String, Object> product) {
        String id   = String.valueOf(product.get("id"));
        String name = String.valueOf(product.getOrDefault("name", ""));

        @SuppressWarnings("unchecked")
        List<String> tags = (List<String>) product.getOrDefault("tags", List.of());

        String content = """
            Product: %s
            Category: %s
            Brand: %s
            Description: %s
            Tags: %s
            Price: %s
            """.formatted(
                name,
                product.getOrDefault("category", ""),
                product.getOrDefault("brand", ""),
                product.getOrDefault("description", ""),
                String.join(", ", tags),
                product.getOrDefault("price", "")
            );

        Document doc = new Document(content, Map.of(
            "productId", id,
            "name",      name,
            "category",  String.valueOf(product.getOrDefault("category", "")),
            "price",     String.valueOf(product.getOrDefault("price", "0")),
            "imageUrl",  String.valueOf(product.getOrDefault("imageUrl", "")),
            "rating",    String.valueOf(product.getOrDefault("rating", "0"))
        ));

        vectorStore.add(List.of(doc));
        log.info("[VectorStore] Indexed product: {} ({})", name, id);
    }

    // ─── Cart analysis ────────────────────────────────────────────────────────

    public CartAnalysisResponse analyzeCart(CartAnalysisRequest request) {
        String cartSummary = buildCartSummary(request);

        String prompt = """
            Analyse this shopping cart and suggest improvements.

            %s

            Return ONLY valid JSON with this exact structure:
            {
              "upsell":   [{"productId":"","productName":"","reason":"","relevanceScore":0.0}],
              "crossSell":[{"productId":"","productName":"","reason":"","relevanceScore":0.0}],
              "personalizedMessage": "",
              "abandonmentRisks": ["risk1","risk2"]
            }
            Suggest 2 upsell items and 3 cross-sell items.
            """.formatted(cartSummary);

        String raw = recommendationChatClient.prompt().user(prompt).call().content();
        return parseCartAnalysis(raw);
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private String buildRecommendationPrompt(RecommendationRequest req) {
        return """
            Generate personalized product recommendations for an e-commerce customer.

            Customer context:
            - User ID: %s
            - Category of interest: %s
            - Maximum budget: %s
            - Recently viewed product IDs: %s
            - Past purchase IDs: %s
            - Currently viewing: %s

            Return ONLY a JSON array of %d products, each with:
            {"productId":"","productName":"","relevanceScore":0.0,"reason":""}
            """.formatted(
                req.getUserId(),
                req.getCategory() != null ? req.getCategory() : "any",
                req.getMaxBudget() != null ? "$" + req.getMaxBudget() : "no limit",
                req.getRecentlyViewedProductIds(),
                req.getPurchasedProductIds(),
                req.getCurrentProductId(),
                req.getLimit() != null ? req.getLimit() : 5
            );
    }

    private List<ProductSuggestion> parseAndEnrichSuggestions(String raw,
                                                                RecommendationRequest req) {
        try {
            String clean = raw.replaceAll("(?s)```(?:json)?|```", "").trim();
            // handle leading text before the JSON array
            int arrayStart = clean.indexOf('[');
            if (arrayStart > 0) clean = clean.substring(arrayStart);

            List<Map<String, Object>> parsed =
                objectMapper.readValue(clean, new TypeReference<>() {});

            return parsed.stream().map(item -> {
                String pid = String.valueOf(item.get("productId"));
                double score = Double.parseDouble(
                    String.valueOf(item.getOrDefault("relevanceScore", "0.5")));

                Map<String, Object> productData = Map.of();
                try { productData = productServiceClient.getProductById(pid); }
                catch (Exception ignored) {}

                return ProductSuggestion.builder()
                    .productId(pid)
                    .productName(String.valueOf(
                        item.getOrDefault("productName",
                            productData.getOrDefault("name", "Unknown"))))
                    .relevanceScore(score)
                    .reason(String.valueOf(item.getOrDefault("reason", "")))
                    .price(productData.containsKey("price")
                        ? new BigDecimal(String.valueOf(productData.get("price"))) : null)
                    .imageUrl(String.valueOf(productData.getOrDefault("imageUrl", "")))
                    .category(String.valueOf(
                        productData.getOrDefault("category",
                            req.getCategory() != null ? req.getCategory() : "")))
                    .build();
            }).collect(Collectors.toList());

        } catch (Exception e) {
            log.error("[Groq] Failed to parse recommendation JSON: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private void persistRecommendations(String userId,
                                         List<ProductSuggestion> suggestions,
                                         ProductRecommendation.RecommendationType type) {
        List<ProductRecommendation> entities = suggestions.stream().map(s ->
            ProductRecommendation.builder()
                .userId(userId)
                .productId(s.getProductId())
                .productName(s.getProductName())
                .relevanceScore(s.getRelevanceScore() != null
                    ? BigDecimal.valueOf(s.getRelevanceScore()) : BigDecimal.ZERO)
                .recommendationType(type)
                .reason(s.getReason())
                .build()
        ).collect(Collectors.toList());
        recommendationRepository.saveAll(entities);
    }

    private String extractLeadText(String raw) {
        int arrayStart = raw.indexOf('[');
        return arrayStart > 0 ? raw.substring(0, arrayStart).trim()
                               : "Groq-powered recommendations based on your profile.";
    }

    private ProductSuggestion docToSuggestion(Document doc) {
        Map<String, Object> meta = doc.getMetadata();
        return ProductSuggestion.builder()
            .productId(String.valueOf(meta.get("productId")))
            .productName(String.valueOf(meta.get("name")))
            .category(String.valueOf(meta.get("category")))
            .imageUrl(String.valueOf(meta.get("imageUrl")))
            .price(meta.containsKey("price")
                ? new BigDecimal(String.valueOf(meta.get("price"))) : null)
            .rating(meta.containsKey("rating")
                ? Double.parseDouble(String.valueOf(meta.get("rating"))) : null)
            .build();
    }

    private boolean priceFilter(ProductSuggestion p, SemanticSearchRequest req) {
        if (p.getPrice() == null) return true;
        if (req.getMinPrice() != null && p.getPrice().compareTo(req.getMinPrice()) < 0)
            return false;
        return req.getMaxPrice() == null || p.getPrice().compareTo(req.getMaxPrice()) <= 0;
    }

    private String generateSearchInsight(String query, List<ProductSuggestion> results) {
        if (results.isEmpty()) return "No matching products found for your search.";
        try {
            String topNames = results.stream().limit(3)
                .map(ProductSuggestion::getProductName)
                .collect(Collectors.joining(", "));
            return recommendationChatClient.prompt()
                .user("In one sentence, describe what this shopper is looking for: \""
                      + query + "\". Top results include: " + topNames + ".")
                .call().content();
        } catch (Exception e) {
            return "Found " + results.size() + " products matching your search.";
        }
    }

    private String buildCartSummary(CartAnalysisRequest req) {
        StringBuilder sb = new StringBuilder("Cart:\n");
        req.getCartItems().forEach(item ->
            sb.append("  • ").append(item.getProductName())
              .append("  qty=").append(item.getQuantity())
              .append("  $").append(item.getPrice())
              .append("  [").append(item.getCategory()).append("]\n"));
        sb.append("Cart total: $").append(req.getCartTotal());
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private CartAnalysisResponse parseCartAnalysis(String raw) {
        try {
            String clean = raw.replaceAll("(?s)```(?:json)?|```", "").trim();
            int objStart = clean.indexOf('{');
            if (objStart > 0) clean = clean.substring(objStart);

            Map<String, Object> parsed =
                objectMapper.readValue(clean, new TypeReference<>() {});

            return CartAnalysisResponse.builder()
                .upsellSuggestions(mapSuggestions(parsed, "upsell"))
                .crossSellSuggestions(mapSuggestions(parsed, "crossSell"))
                .personalizedMessage(
                    (String) parsed.getOrDefault("personalizedMessage", ""))
                .abandonmentRiskFactors(
                    (List<String>) parsed.getOrDefault("abandonmentRisks", List.of()))
                .build();
        } catch (Exception e) {
            log.error("[Groq] Failed to parse cart analysis: {}", e.getMessage());
            return CartAnalysisResponse.builder()
                .upsellSuggestions(List.of())
                .crossSellSuggestions(List.of())
                .build();
        }
    }

    @SuppressWarnings("unchecked")
    private List<ProductSuggestion> mapSuggestions(Map<String, Object> parsed, String key) {
        List<Map<String, Object>> raw =
            (List<Map<String, Object>>) parsed.getOrDefault(key, List.of());
        return raw.stream().map(item -> ProductSuggestion.builder()
            .productId(String.valueOf(item.getOrDefault("productId", "")))
            .productName(String.valueOf(item.getOrDefault("productName", "")))
            .reason(String.valueOf(item.getOrDefault("reason", "")))
            .relevanceScore(Double.parseDouble(
                String.valueOf(item.getOrDefault("relevanceScore", "0.5"))))
            .build()).collect(Collectors.toList());
    }
}
