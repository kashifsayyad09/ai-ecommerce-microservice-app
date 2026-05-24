package com.ecommerce.ai.service;

import com.ecommerce.ai.client.OrderServiceClient;
import com.ecommerce.ai.client.ProductServiceClient;
import com.ecommerce.ai.dto.AiDtos.*;
import com.ecommerce.ai.model.ChatMessage;
import com.ecommerce.ai.model.ChatSession;
import com.ecommerce.ai.repository.ChatMessageRepository;
import com.ecommerce.ai.repository.ChatSessionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiShoppingAssistantService {

    @Qualifier("shoppingAssistantChatClient")
    private final ChatClient shoppingAssistantChatClient;

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ProductServiceClient productServiceClient;
    private final OrderServiceClient orderServiceClient;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final InMemoryChatMemory chatMemory;

    private static final String SESSION_CACHE_PREFIX = "groq:session:";
    private static final Duration SESSION_CACHE_TTL  = Duration.ofHours(2);

    // ─── Public API ──────────────────────────────────────────────────────────

    /**
     * Blocking chat: sends message to Groq (llama3-70b), returns full response.
     * Groq typically responds in < 1 second for most messages.
     */
    @Transactional
    public ChatResponse chat(ChatRequest request) {
        long start = System.currentTimeMillis();

        ChatSession session = getOrCreateSession(request);
        String enrichedMessage = buildEnrichedMessage(request);

        log.info("[Groq] Chat request — user: {}, session: {}, model: llama3-70b-8192",
                request.getUserId(), session.getId());

        String aiResponse = shoppingAssistantChatClient
            .prompt()
            .advisors(a -> a.param(
                MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY,
                session.getId().toString()))
            .user(enrichedMessage)
            .call()
            .content();

        long elapsed = System.currentTimeMillis() - start;
        log.info("[Groq] Response in {}ms ({} chars)", elapsed, aiResponse.length());

        persistMessages(session, request.getMessage(), aiResponse, elapsed);

        List<ProductSuggestion> suggestions =
            extractProductSuggestions(aiResponse, request);

        return ChatResponse.builder()
            .sessionId(session.getId().toString())
            .response(aiResponse)
            .model("llama3-70b-8192@groq")
            .responseTimeMs(elapsed)
            .suggestedProducts(suggestions)
            .timestamp(LocalDateTime.now())
            .build();
    }

    /**
     * Streaming chat via Server-Sent Events.
     * Groq streams tokens at ~500 tokens/sec — near-instant first token.
     */
    public Flux<String> chatStream(ChatRequest request) {
        ChatSession session = getOrCreateSession(request);
        String enrichedMessage = buildEnrichedMessage(request);

        log.info("[Groq] Streaming chat — user: {}, session: {}",
                request.getUserId(), session.getId());

        StringBuilder buffer = new StringBuilder();
        long[] startMs = {System.currentTimeMillis()};

        return shoppingAssistantChatClient
            .prompt()
            .advisors(a -> a.param(
                MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY,
                session.getId().toString()))
            .user(enrichedMessage)
            .stream()
            .content()
            .doOnNext(buffer::append)
            .doOnComplete(() -> {
                long elapsed = System.currentTimeMillis() - startMs[0];
                log.info("[Groq] Stream complete in {}ms — {} chars streamed",
                        elapsed, buffer.length());
                // Persist the full assembled response asynchronously
                persistMessages(session, request.getMessage(),
                                buffer.toString(), elapsed);
            })
            .doOnError(e -> log.error("[Groq] Stream error for session {}: {}",
                    session.getId(), e.getMessage()));
    }

    // ─── Session management ──────────────────────────────────────────────────

    public List<ChatSession> getUserSessions(String userId) {
        return chatSessionRepository
            .findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId);
    }

    @Transactional
    public void endSession(UUID sessionId, String userId) {
        chatSessionRepository.findByIdAndUserId(sessionId, userId).ifPresent(s -> {
            s.setIsActive(false);
            chatSessionRepository.save(s);
            // evict from cache
            redisTemplate.delete(SESSION_CACHE_PREFIX + sessionId);
            log.info("Session ended: {}", sessionId);
        });
    }

    // ─── Private helpers ─────────────────────────────────────────────────────

    @Transactional
    public ChatSession getOrCreateSession(ChatRequest request) {
        if (request.getSessionId() != null && !request.getSessionId().isBlank()) {
            return chatSessionRepository
                .findByIdAndUserId(UUID.fromString(request.getSessionId()),
                                   request.getUserId())
                .orElseGet(() -> createNewSession(request));
        }
        return createNewSession(request);
    }

    private ChatSession createNewSession(ChatRequest request) {
        ChatSession session = ChatSession.builder()
            .userId(request.getUserId())
            .sessionName("Shopping Session — " + LocalDateTime.now())
            .sessionType(ChatSession.SessionType.GENERAL)
            .isActive(true)
            .build();
        return chatSessionRepository.save(session);
    }

    /**
     * Enrich the raw user message with live context:
     *   • currently viewed products (from product-service)
     *   • recent order history       (from order-service)
     *   • user preferences / page context
     */
    private String buildEnrichedMessage(ChatRequest request) {
        StringBuilder ctx = new StringBuilder();
        ctx.append("User message: ").append(request.getMessage()).append("\n\n");

        // Viewed products
        if (request.getProductIds() != null && !request.getProductIds().isEmpty()) {
            try {
                List<Map<String, Object>> products =
                    productServiceClient.getProductsByIds(request.getProductIds());
                if (!products.isEmpty()) {
                    ctx.append("Products the user is currently viewing:\n");
                    products.forEach(p ->
                        ctx.append("  • ").append(p.get("name"))
                           .append("  ID=").append(p.get("id"))
                           .append("  $").append(p.get("price"))
                           .append("  ★").append(p.get("rating")).append("\n"));
                    ctx.append("\n");
                }
            } catch (Exception e) {
                log.warn("Could not fetch viewed products: {}", e.getMessage());
            }
        }

        // Order history
        try {
            List<Map<String, Object>> orders =
                orderServiceClient.getOrderHistory(request.getUserId(), 3);
            if (!orders.isEmpty()) {
                ctx.append("User's recent orders:\n");
                orders.forEach(o ->
                    ctx.append("  • Order ").append(o.get("orderNumber"))
                       .append("  Status: ").append(o.get("status"))
                       .append("  Total: $").append(o.get("totalAmount")).append("\n"));
                ctx.append("\n");
            }
        } catch (Exception e) {
            log.warn("Could not fetch order history: {}", e.getMessage());
        }

        // User preferences
        if (request.getUserPreferences() != null && !request.getUserPreferences().isEmpty()) {
            ctx.append("Known user preferences: ")
               .append(request.getUserPreferences()).append("\n\n");
        }

        // Page / context hint
        if (request.getContext() != null && !request.getContext().isBlank()) {
            ctx.append("Page context: ").append(request.getContext()).append("\n");
        }

        return ctx.toString();
    }

    private void persistMessages(ChatSession session,
                                  String userMsg, String aiMsg, long responseMs) {
        chatMessageRepository.save(ChatMessage.builder()
            .session(session)
            .role(ChatMessage.MessageRole.USER)
            .content(userMsg)
            .build());

        chatMessageRepository.save(ChatMessage.builder()
            .session(session)
            .role(ChatMessage.MessageRole.ASSISTANT)
            .content(aiMsg)
            .modelUsed("llama3-70b-8192@groq")
            .responseTimeMs(responseMs)
            .build());
    }

    private List<ProductSuggestion> extractProductSuggestions(String response,
                                                               ChatRequest request) {
        List<ProductSuggestion> suggestions = new ArrayList<>();
        if (request.getProductIds() == null || request.getProductIds().isEmpty())
            return suggestions;
        try {
            productServiceClient.getProductsByIds(request.getProductIds())
                .forEach(p -> suggestions.add(ProductSuggestion.builder()
                    .productId((String) p.get("id"))
                    .productName((String) p.get("name"))
                    .category((String) p.get("category"))
                    .imageUrl((String) p.get("imageUrl"))
                    .build()));
        } catch (Exception ignored) {}
        return suggestions;
    }
}
