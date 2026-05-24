package com.ecommerce.ai.service;

import com.ecommerce.ai.dto.AiDtos.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiContentGenerationService {

    @Qualifier("contentGenerationChatClient")
    private final ChatClient contentChatClient;

    private final ObjectMapper objectMapper;

    // ─── Product description ──────────────────────────────────────────────────

    /**
     * Generate SEO-optimised product descriptions via Groq (llama3-70b-8192).
     */
    public ProductDescriptionResponse generateProductDescription(
            ProductDescriptionRequest req) {

        log.info("[Groq] Generating description for: {}", req.getProductName());

        String prompt = """
            Generate compelling e-commerce product content for the item below.
            Return ONLY valid JSON — no markdown, no code fences, no extra text.

            Product details:
            - Name: %s
            - Category: %s
            - Features: %s
            - Specifications: %s
            - Target audience: %s
            - Tone: %s

            Required JSON structure:
            {
              "shortDescription": "2–3 sentence summary",
              "longDescription":  "150–200 word detailed description",
              "bulletPoints":     ["feature1","feature2","feature3","feature4","feature5"],
              "seoKeywords":      ["kw1","kw2","kw3","kw4","kw5"],
              "metaDescription":  "SEO meta description ≤160 characters"
            }
            """.formatted(
                req.getProductName(),
                req.getCategory() != null ? req.getCategory() : "general",
                req.getFeatures(),
                req.getSpecifications(),
                req.getTargetAudience() != null ? req.getTargetAudience() : "general consumers",
                req.getTone() != null ? req.getTone() : "professional"
            );

        String raw = contentChatClient.prompt().user(prompt).call().content();
        return parseDescription(raw);
    }

    // ─── Price intelligence ───────────────────────────────────────────────────

    /**
     * AI-powered competitive pricing analysis via Groq.
     */
    public PriceIntelligenceResponse analyzePricing(PriceIntelligenceRequest req) {
        log.info("[Groq] Pricing analysis for: {}", req.getProductId());

        String prompt = """
            Analyse the competitive pricing for this product and recommend
            an optimal price. Return ONLY valid JSON — no extra text.

            Product: %s  (Category: %s)
            Current price: $%s
            Competitor prices: %s
            Market data: %s

            Required JSON structure:
            {
              "recommendedPrice":    0.00,
              "pricingStrategy":     "strategy name",
              "reasoning":           "2–3 sentence explanation",
              "competitivenessScore": 0.0,
              "insights": ["insight1","insight2","insight3"]
            }
            competitivenessScore: 0.0 (very uncompetitive) → 1.0 (highly competitive).
            """.formatted(
                req.getProductName(), req.getCategory(),
                req.getCurrentPrice(), req.getCompetitorPrices(),
                req.getMarketData()
            );

        String raw = contentChatClient.prompt().user(prompt).call().content();
        return parsePricing(raw, req);
    }

    // ─── Product comparison ───────────────────────────────────────────────────

    /**
     * AI-generated side-by-side product comparison.
     */
    public String compareProducts(List<String> productIds,
                                   List<Map<String, Object>> products) {
        String details = products.stream()
            .map(p -> "  • %s — %s  |  $%s  |  ★%s".formatted(
                p.get("name"), p.get("description"),
                p.get("price"), p.get("rating")))
            .reduce("", (a, b) -> a + "\n" + b);

        log.info("[Groq] Comparing {} products", products.size());

        return contentChatClient.prompt()
            .user("""
                A customer is trying to decide between these products.
                Provide a clear, structured comparison with:
                1. A quick summary table (Name | Price | Best for)
                2. Pros and cons of each
                3. A final "Best Pick" recommendation with justification

                Products:
                """ + details)
            .call()
            .content();
    }

    // ─── Private parsers ──────────────────────────────────────────────────────

    private ProductDescriptionResponse parseDescription(String raw) {
        try {
            String clean = stripFences(raw);
            Map<String, Object> parsed =
                objectMapper.readValue(clean, new TypeReference<>() {});
            return ProductDescriptionResponse.builder()
                .shortDescription(str(parsed, "shortDescription"))
                .longDescription(str(parsed, "longDescription"))
                .bulletPoints((List<String>) parsed.getOrDefault("bulletPoints", List.of()))
                .seoKeywords((List<String>) parsed.getOrDefault("seoKeywords", List.of()))
                .metaDescription(str(parsed, "metaDescription"))
                .build();
        } catch (Exception e) {
            log.error("[Groq] Failed to parse description: {}", e.getMessage());
            return ProductDescriptionResponse.builder().build();
        }
    }

    private PriceIntelligenceResponse parsePricing(String raw,
                                                     PriceIntelligenceRequest req) {
        try {
            String clean = stripFences(raw);
            Map<String, Object> parsed =
                objectMapper.readValue(clean, new TypeReference<>() {});
            return PriceIntelligenceResponse.builder()
                .productId(req.getProductId())
                .recommendedPrice(new BigDecimal(
                    String.valueOf(parsed.getOrDefault("recommendedPrice",
                                                        req.getCurrentPrice()))))
                .pricingStrategy(str(parsed, "pricingStrategy"))
                .reasoning(str(parsed, "reasoning"))
                .competitivenessScore(Double.parseDouble(
                    String.valueOf(parsed.getOrDefault("competitivenessScore", "0.5"))))
                .insights((List<String>) parsed.getOrDefault("insights", List.of()))
                .build();
        } catch (Exception e) {
            log.error("[Groq] Failed to parse pricing: {}", e.getMessage());
            return PriceIntelligenceResponse.builder()
                .productId(req.getProductId())
                .recommendedPrice(req.getCurrentPrice())
                .build();
        }
    }

    private String stripFences(String raw) {
        String clean = raw.replaceAll("(?s)```(?:json)?|```", "").trim();
        int start = clean.indexOf('{');
        return start > 0 ? clean.substring(start) : clean;
    }

    private String str(Map<String, Object> map, String key) {
        return String.valueOf(map.getOrDefault(key, ""));
    }
}
