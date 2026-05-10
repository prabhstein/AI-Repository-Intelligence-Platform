package com.prabhstein.airepo.embedding;

import com.prabhstein.airepo.config.AppProperties;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class OpenAiEmbeddingClient implements EmbeddingClient {
    private static final Logger log = LoggerFactory.getLogger(OpenAiEmbeddingClient.class);
    private static final int FALLBACK_DIMENSIONS = 1536;
    private static final Pattern CITATION_PATTERN = Pattern.compile("\\[(\\d+)]\\s+([^\\n]+)\\n");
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
        if (!hasUsableApiKey()) {
            return localEmbedding(input, "missing-or-placeholder-key");
        }
        long start = System.nanoTime();
        try {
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
        } catch (RuntimeException ex) {
            return localEmbedding(input, ex.getClass().getSimpleName());
        }
    }

    @Override
    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 750, multiplier = 2.0))
    public String complete(String prompt) {
        if (!hasUsableApiKey()) {
            return localCompletion(prompt, "OpenAI is not configured with a valid API key.");
        }
        try {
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
        } catch (RuntimeException ex) {
            return localCompletion(prompt, "OpenAI completion failed: " + ex.getClass().getSimpleName() + ".");
        }
    }

    private boolean hasUsableApiKey() {
        String apiKey = properties.openai().apiKey();
        return apiKey != null && !apiKey.isBlank() && !"your-key".equals(apiKey);
    }

    private double[] localEmbedding(String input, String reason) {
        log.warn("using_local_embedding_fallback reason={}", reason);
        meterRegistry.counter("embedding.fallback.generated").increment();
        double[] vector = new double[FALLBACK_DIMENSIONS];
        Arrays.stream(input.toLowerCase().split("[^a-z0-9_.$/-]+"))
                .filter(token -> !token.isBlank())
                .forEach(token -> addToken(vector, token));
        normalize(vector);
        return vector;
    }

    private void addToken(double[] vector, String token) {
        int hash = token.hashCode();
        int index = Math.floorMod(hash, vector.length);
        vector[index] += hash % 2 == 0 ? 1.0 : -1.0;
        if (token.length() > 4) {
            int secondary = Math.floorMod((token.substring(0, 4) + token.substring(token.length() - 2)).hashCode(), vector.length);
            vector[secondary] += 0.5;
        }
    }

    private void normalize(double[] vector) {
        double sum = 0.0;
        for (double value : vector) {
            sum += value * value;
        }
        double length = Math.sqrt(sum);
        if (length == 0.0) {
            vector[0] = 1.0;
            return;
        }
        for (int i = 0; i < vector.length; i++) {
            vector[i] = vector[i] / length;
        }
    }

    private String localCompletion(String prompt, String reason) {
        Matcher matcher = CITATION_PATTERN.matcher(prompt);
        StringBuilder citations = new StringBuilder();
        int count = 0;
        while (matcher.find() && count < 5) {
            if (count > 0) {
                citations.append("\n");
            }
            citations.append("- ").append(matcher.group(2));
            count++;
        }
        if (count == 0) {
            return reason + " I could not find enough retrieved repository context to answer safely.";
        }
        return reason + " I can still provide the most relevant repository references from semantic retrieval:\n" + citations;
    }
}
