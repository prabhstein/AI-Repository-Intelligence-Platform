package com.prabhstein.airepo.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank String workspaceRoot,
        @Min(1) long maxRepositoryBytes,
        @Valid Indexing indexing,
        @Valid OpenAi openai
) {
    public record Indexing(
            @Min(1) long maxFileBytes,
            @Min(10) int chunkTargetLines,
            @Min(0) int chunkOverlapLines
    ) {
    }

    public record OpenAi(
            String apiKey,
            @NotBlank String embeddingModel,
            @NotBlank String chatModel,
            @NotBlank String baseUrl,
            @Min(1) int timeoutSeconds
    ) {
    }
}
