package com.prabhstein.airepo.embedding;

import com.prabhstein.airepo.common.BadRequestException;
import com.prabhstein.airepo.config.AppProperties;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class OpenAiEmbeddingClient implements EmbeddingClient {
    private final AppProperties properties;
    private final RestClient restClient;
    private final MeterRegistry meterRegistry;

    public OpenAiEmbeddingClient(AppProperties properties, RestClient openAiRestClient, MeterRegistry meterRegistry) {
        this.properties = properties;
        this.restClient = openAiRestClient;
        this.meterRegistry = meterRegistry;
    }

    @Override
    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 750, multiplier = 2.0))
    public double[] embed(String input) {
        requireApiKey();
        long start = System.nanoTime();
        Map<?, ?> response = restClient.post()
                .uri("/embeddings")
                .body(Map.of("model", properties.openai().embeddingModel(), "input", input))
                .retrieve()
                .body(Map.class);
        meterRegistry.timer("embedding.generation.latency").record(Duration.ofNanos(System.nanoTime() - start));
        List<?> data = (List<?>) response.get("data");
        Map<?, ?> first = (Map<?, ?>) data.getFirst();
        List<?> embedding = (List<?>) first.get("embedding");
        double[] vector = new double[embedding.size()];
        for (int i = 0; i < embedding.size(); i++) {
            vector[i] = ((Number) embedding.get(i)).doubleValue();
        }
        meterRegistry.counter("embedding.generated").increment();
        return vector;
    }

    @Override
    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 750, multiplier = 2.0))
    public String complete(String prompt) {
        requireApiKey();
        Map<?, ?> response = restClient.post()
                .uri("/chat/completions")
                .body(Map.of(
                        "model", properties.openai().chatModel(),
                        "temperature", 0.1,
                        "messages", List.of(
                                Map.of("role", "system", "content", "You answer only from supplied repository context. If context is insufficient, say so."),
                                Map.of("role", "user", "content", prompt))))
                .retrieve()
                .body(Map.class);
        List<?> choices = (List<?>) response.get("choices");
        Map<?, ?> first = (Map<?, ?>) choices.getFirst();
        Map<?, ?> message = (Map<?, ?>) first.get("message");
        Object usage = response.get("usage");
        if (usage instanceof Map<?, ?> usageMap && usageMap.get("total_tokens") instanceof Number tokens) {
            meterRegistry.counter("llm.token.usage").increment(tokens.doubleValue());
        }
        return String.valueOf(message.get("content"));
    }

    private void requireApiKey() {
        if (properties.openai().apiKey() == null || properties.openai().apiKey().isBlank()) {
            throw new BadRequestException("OPENAI_API_KEY is required for embeddings and Q&A");
        }
    }
}
