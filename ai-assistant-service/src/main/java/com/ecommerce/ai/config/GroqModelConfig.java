package com.ecommerce.ai.config;

import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Central reference for all available Groq models and their characteristics.
 *
 * Change the active model at runtime via the GROQ_CHAT_MODEL environment variable,
 * or update spring.ai.openai.chat.options.model in application.yml.
 */
@Component
@Getter
public class GroqModelConfig {

    /**
     * All models currently available on Groq (May 2025).
     * Key   = model ID to pass in API requests
     * Value = human description
     */
    public static final Map<String, String> AVAILABLE_MODELS = Map.of(
        "llama3-70b-8192",           "Meta Llama 3 70B  — best quality, 8k ctx  [DEFAULT]",
        "llama3-8b-8192",            "Meta Llama 3 8B   — fastest, 8k ctx",
        "llama-3.1-70b-versatile",   "Meta Llama 3.1 70B — latest, 128k ctx",
        "llama-3.1-8b-instant",      "Meta Llama 3.1 8B  — ultra-fast instant",
        "mixtral-8x7b-32768",        "Mistral MoE 8×7B  — 32k ctx, great reasoning",
        "gemma2-9b-it",              "Google Gemma 2 9B  — instruction-tuned",
        "gemma-7b-it",               "Google Gemma 7B    — lightweight"
    );

    /**
     * Recommended model per use-case.
     */
    public static final Map<String, String> RECOMMENDED = Map.of(
        "chat",         "llama3-70b-8192",
        "fast",         "llama3-8b-8192",
        "long-context", "llama-3.1-70b-versatile",
        "reasoning",    "mixtral-8x7b-32768"
    );

    public List<Map<String, String>> listModels() {
        return AVAILABLE_MODELS.entrySet().stream()
            .map(e -> Map.of("id", e.getKey(), "description", e.getValue()))
            .toList();
    }
}
