package com.prabhstein.airepo.repo.dto;

import com.prabhstein.airepo.repo.RepositoryRecord;
import com.prabhstein.airepo.repo.RepositoryStatus;

import java.time.Instant;
import java.util.UUID;

public record RepositoryResponse(
        UUID id,
        String name,
        String remoteUrl,
        RepositoryStatus status,
        Instant lastIndexedAt,
        long repositoryBytes,
        long chunkCount,
        String indexingError
) {
    public static RepositoryResponse from(RepositoryRecord repository) {
        return new RepositoryResponse(
                repository.id(),
                repository.name(),
                repository.remoteUrl(),
                repository.status(),
                repository.lastIndexedAt(),
                repository.repositoryBytes(),
                repository.chunkCount(),
                repository.indexingError());
    }
}
