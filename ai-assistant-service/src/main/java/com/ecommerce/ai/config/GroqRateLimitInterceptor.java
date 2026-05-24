package com.ecommerce.ai.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Token-bucket rate limiter for Groq API requests.
 *
 * Groq free tier:  30 requests/minute, 14,400 tokens/minute
 * Groq paid tier:  14,400 requests/minute
 *
 * This interceptor enforces a configurable RPM ceiling so the app
 * gracefully degrades instead of receiving 429 errors.
 */
@Component
@Slf4j
public class GroqRateLimitInterceptor implements ClientHttpRequestInterceptor {

    private final int maxRpm;
    private final AtomicInteger requestsThisMinute = new AtomicInteger(0);
    private final AtomicLong windowStart = new AtomicLong(Instant.now().getEpochSecond());
    private final Semaphore semaphore;

    public GroqRateLimitInterceptor(
            @Value("${groq.rate-limit.requests-per-minute:30}") int maxRpm) {
        this.maxRpm    = maxRpm;
        this.semaphore = new Semaphore(maxRpm, true);
        log.info("[Groq] Rate limiter initialised — max {} req/min", maxRpm);
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request,
                                         byte[] body,
                                         ClientHttpRequestExecution execution)
            throws IOException {

        resetWindowIfNeeded();

        if (requestsThisMinute.get() >= maxRpm) {
            long waitMs = msUntilNextWindow();
            log.warn("[Groq] Rate limit approaching — waiting {}ms before sending request",
                     waitMs);
            try {
                TimeUnit.MILLISECONDS.sleep(waitMs);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
            resetWindowIfNeeded();
        }

        requestsThisMinute.incrementAndGet();
        log.debug("[Groq] Request {}/{} in current window", requestsThisMinute.get(), maxRpm);

        return execution.execute(request, body);
    }

    private void resetWindowIfNeeded() {
        long now = Instant.now().getEpochSecond();
        long windowAge = now - windowStart.get();
        if (windowAge >= 60) {
            windowStart.set(now);
            requestsThisMinute.set(0);
            log.debug("[Groq] Rate-limit window reset");
        }
    }

    private long msUntilNextWindow() {
        long elapsed = Instant.now().getEpochSecond() - windowStart.get();
        return Math.max(0, (60 - elapsed) * 1000L);
    }
}
