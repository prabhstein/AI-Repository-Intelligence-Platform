package com.prabhstein.airepo.repo;

import java.time.Instant;
import java.util.UUID;

public record RepositoryRecord(
        UUID id,
        String name,
        String remoteUrl,
        String defaultBranch,
        String localPath,
        RepositoryStatus status,
        Instant lastIndexedAt,
        Instant indexingStartedAt,
        Instant indexingFinishedAt,
        String indexingError,
        long repositoryBytes,
        long chunkCount,
        Instant createdAt,
        Instant updatedAt
) {
}
