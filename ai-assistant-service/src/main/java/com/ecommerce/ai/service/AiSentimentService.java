package com.ecommerce.ai.service;

import com.ecommerce.ai.dto.AiDtos.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiSentimentService {

    @Qualifier("sentimentAnalysisChatClient")
    private final ChatClient sentimentChatClient;

    private final ObjectMapper objectMapper;

    /**
     * Analyse sentiment of a single product review using Groq (llama3-70b-8192).
     * Typical latency < 500ms thanks to Groq's LPU hardware.
     */
    public SentimentResponse analyzeSentiment(SentimentRequest request) {
        log.info("[Groq] Sentiment analysis — review: {}", request.getReviewId());

        String raw = sentimentChatClient
            .prompt()
            .user("Analyse the sentiment of this product review:\n\n"
                  + request.getReviewText())
            .call()
            .content();

        return parseSentiment(raw, request);
    }

    /**
     * Batch sentiment — calls Groq once per review (parallelised via streams).
     * Consider batching if volume is high and you need to stay within rate limits.
     */
    public List<SentimentResponse> analyzeBatch(List<SentimentRequest> requests) {
        return requests.parallelStream()
            .map(this::analyzeSentiment)
            .toList();
    }

    /**
     * Summarise a list of reviews into a concise paragraph using Groq.
     */
    public String summarizeReviews(String productId, List<String> reviews) {
        if (reviews == null || reviews.isEmpty())
            return "No reviews available for product " + productId + ".";

        String joined = String.join("\n---\n", reviews);
        String prompt = """
            Summarise the following customer reviews for product "%s".
            Write 3–4 sentences covering:
            1. Overall sentiment
            2. Most praised aspects
            3. Most common complaints
            4. Final recommendation

            Reviews:
            %s
            """.formatted(productId, joined);

        log.info("[Groq] Summarising {} review(s) for product: {}",
                reviews.size(), productId);
        return sentimentChatClient.prompt().user(prompt).call().content();
    }

    // ─── Private ──────────────────────────────────────────────────────────────

    private SentimentResponse parseSentiment(String raw, SentimentRequest req) {
        try {
            String clean = raw.replaceAll("(?s)```(?:json)?|```", "").trim();
            int objStart = clean.indexOf('{');
            if (objStart > 0) clean = clean.substring(objStart);

            Map<String, Object> parsed =
                objectMapper.readValue(clean, new TypeReference<>() {});

            return SentimentResponse.builder()
                .reviewId(req.getReviewId())
                .productId(req.getProductId())
                .sentiment(String.valueOf(parsed.getOrDefault("sentiment", "NEUTRAL")))
                .score(Double.parseDouble(
                    String.valueOf(parsed.getOrDefault("score", "0.5"))))
                .keyAspects((List<String>) parsed.getOrDefault("key_aspects", List.of()))
                .summary(String.valueOf(parsed.getOrDefault("summary", "")))
                .build();
        } catch (Exception e) {
            log.error("[Groq] Failed to parse sentiment JSON: {}", e.getMessage());
            return SentimentResponse.builder()
                .reviewId(req.getReviewId())
                .productId(req.getProductId())
                .sentiment("NEUTRAL")
                .score(0.5)
                .build();
        }
    }
}
