package com.prabhstein.airepo.search.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SearchRequest(
        @NotNull UUID repositoryId,
        @NotBlank String query,
        @Min(1) @Max(20) Integer topK
) {
    public int effectiveTopK() {
        return topK == null ? 8 : topK;
    }
}
