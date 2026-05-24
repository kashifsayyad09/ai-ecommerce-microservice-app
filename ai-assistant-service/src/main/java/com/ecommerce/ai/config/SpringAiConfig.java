package com.ecommerce.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.vectorstore.PgVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Spring AI configuration — uses Groq Cloud as the LLM provider.
 *
 * Groq exposes an OpenAI-compatible REST API, so we reuse
 * OpenAiChatModel / OpenAiEmbeddingModel and simply point them at:
 *   https://api.groq.com/openai/v1
 *
 * Supported Groq models (as of 2024):
 *   llama3-70b-8192          ← default (best quality)
 *   llama3-8b-8192           ← fastest / cheapest
 *   llama-3.1-70b-versatile  ← latest Llama 3.1
 *   mixtral-8x7b-32768       ← 32k context window
 *   gemma2-9b-it             ← Google Gemma 2
 *
 * Embeddings: Groq doesn't offer an embedding endpoint, so we use
 * a configurable secondary OpenAI-compatible provider
 * (default: OpenAI text-embedding-3-small; can be swapped for a
 *  local Ollama nomic-embed-text endpoint).
 */
@Configuration
public class SpringAiConfig {

    // ── Groq chat settings ──────────────────────────────────────────────────
    @Value("${spring.ai.openai.api-key}")
    private String groqApiKey;

    @Value("${spring.ai.openai.base-url:https://api.groq.com/openai/v1}")
    private String groqBaseUrl;

    @Value("${spring.ai.openai.chat.options.model:llama3-70b-8192}")
    private String chatModel;

    @Value("${spring.ai.openai.chat.options.temperature:0.7}")
    private Double temperature;

    @Value("${spring.ai.openai.chat.options.max-tokens:2048}")
    private Integer maxTokens;

    // ── Embedding settings (separate provider) ──────────────────────────────
    @Value("${spring.embedding.provider.base-url:https://api.openai.com/v1}")
    private String embeddingBaseUrl;

    @Value("${spring.embedding.provider.api-key}")
    private String embeddingApiKey;

    @Value("${spring.embedding.provider.model:text-embedding-3-small}")
    private String embeddingModel;

    // ═══════════════════════════════════════════════════════════════════════
    //  Low-level API clients
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Groq OpenAI-compatible API client (for chat completions).
     */
    @Bean
    public OpenAiApi groqOpenAiApi() {
        return new OpenAiApi(groqBaseUrl, groqApiKey);
    }

    /**
     * Separate OpenAI-compatible API client used only for embeddings.
     * By default points at OpenAI; set EMBEDDING_BASE_URL=http://ollama:11434/v1
     * and EMBEDDING_API_KEY=ollama to use a local Ollama model instead.
     */
    @Bean
    public OpenAiApi embeddingOpenAiApi() {
        return new OpenAiApi(embeddingBaseUrl, embeddingApiKey);
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Chat model (Groq)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Primary chat model — routes to Groq Cloud (llama3-70b-8192 by default).
     * Groq delivers ~500 tokens/sec, making streaming feel near-instant.
     */
    @Bean
    @Primary
    public OpenAiChatModel groqChatModel(OpenAiApi groqOpenAiApi) {
        return new OpenAiChatModel(groqOpenAiApi,
            OpenAiChatOptions.builder()
                .withModel(chatModel)
                .withTemperature(temperature)
                .withMaxTokens(maxTokens)
                .build());
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Embedding model
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Embedding model — uses OpenAI text-embedding-3-small (or any
     * OpenAI-compatible endpoint configured via EMBEDDING_BASE_URL).
     */
    @Bean
    public OpenAiEmbeddingModel openAiEmbeddingModel(OpenAiApi embeddingOpenAiApi) {
        return new OpenAiEmbeddingModel(embeddingOpenAiApi,
            OpenAiEmbeddingOptions.builder()
                .withModel(embeddingModel)
                .build());
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Vector store
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * PgVector store — stores product embeddings for RAG / semantic search.
     * Requires the pgvector extension enabled in PostgreSQL (see init-db.sql).
     */
    @Bean
    public VectorStore vectorStore(JdbcTemplate jdbcTemplate,
                                   EmbeddingModel openAiEmbeddingModel) {
        return new PgVectorStore(jdbcTemplate, openAiEmbeddingModel);
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Chat memory
    // ═══════════════════════════════════════════════════════════════════════

    @Bean
    public InMemoryChatMemory chatMemory() {
        return new InMemoryChatMemory();
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  ChatClient beans
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Main Shopping Assistant ChatClient.
     *
     * Advisors wired in:
     *   1. MessageChatMemoryAdvisor  — maintains per-session conversation history
     *   2. QuestionAnswerAdvisor     — RAG: retrieves product docs from PgVector
     *                                   before each turn to ground the LLM's answer
     *
     * The system prompt instructs the Groq-hosted Llama3-70B to behave as
     * an expert AI shopping assistant.
     */
    @Bean
    public ChatClient shoppingAssistantChatClient(OpenAiChatModel groqChatModel,
                                                   InMemoryChatMemory chatMemory,
                                                   VectorStore vectorStore) {
        return ChatClient.builder(groqChatModel)
            .defaultSystem("""
                You are an expert AI shopping assistant for a modern e-commerce platform.
                You are powered by Llama3-70B running on Groq — fast, accurate, and helpful.

                Your responsibilities:
                1. Help customers find the perfect product based on their needs, budget, and preferences.
                2. Compare products clearly, highlighting pros, cons, and key differentiators.
                3. Answer questions about specifications, availability, compatibility, and pricing.
                4. Provide personalised recommendations based on browsing and purchase history.
                5. Help track and answer questions about existing orders.
                6. Suggest complementary products (cross-sell) and premium alternatives (upsell).
                7. Keep up with seasonal trends and current promotions.

                Style guidelines:
                - Be concise, friendly, and confident.
                - Use bullet points for comparisons and feature lists.
                - Always state prices and availability when known.
                - If product details are uncertain, say so honestly and direct the user to the product page.
                - Never recommend products outside the user's stated budget without flagging the difference.

                When recommending a product always include:
                  • Product name and ID
                  • 2–3 key features relevant to the user's need
                  • Price (and discount if applicable)
                  • Customer rating (if available)
                """)
            .defaultAdvisors(
                new MessageChatMemoryAdvisor(chatMemory),
                new QuestionAnswerAdvisor(vectorStore)
            )
            .build();
    }

    /**
     * Recommendation ChatClient.
     * Strict JSON-only output — used by AiRecommendationService to get
     * structured product suggestions from Groq.
     */
    @Bean
    public ChatClient recommendationChatClient(OpenAiChatModel groqChatModel) {
        return ChatClient.builder(groqChatModel)
            .defaultSystem("""
                You are a product recommendation engine. Analyse user preferences,
                purchase history, and browsing behaviour to suggest relevant products.
                You MUST respond ONLY with a valid JSON array — no extra text, no markdown,
                no code fences, no preamble. Every element must have:
                  {"productId":"","productName":"","relevanceScore":0.0,"reason":""}
                relevanceScore is a float from 0.0 to 1.0.
                """)
            .build();
    }

    /**
     * Sentiment Analysis ChatClient.
     * Used by AiSentimentService to classify product reviews.
     */
    @Bean
    public ChatClient sentimentAnalysisChatClient(OpenAiChatModel groqChatModel) {
        return ChatClient.builder(groqChatModel)
            .defaultSystem("""
                You are a sentiment analysis engine for product reviews.
                Analyse the review and respond ONLY with valid JSON — no extra text:
                {
                  "sentiment": "POSITIVE" | "NEGATIVE" | "NEUTRAL",
                  "score": 0.0,
                  "key_aspects": ["aspect1", "aspect2"],
                  "summary": "one-line summary"
                }
                score is confidence: 0.0 (low) to 1.0 (high).
                """)
            .build();
    }

    /**
     * Content Generation ChatClient.
     * Used by AiContentGenerationService for product descriptions,
     * pricing intelligence, and product comparisons.
     */
    @Bean
    public ChatClient contentGenerationChatClient(OpenAiChatModel groqChatModel) {
        return ChatClient.builder(groqChatModel)
            .defaultSystem("""
                You are an expert e-commerce content writer and pricing analyst.
                When asked for structured output always respond ONLY with valid JSON
                and no additional text or markdown formatting.
                """)
            .build();
    }
}
