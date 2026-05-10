package com.prabhstein.airepo.indexing;

import java.util.Map;
import java.util.UUID;

public record CodeChunk(
        UUID id,
        UUID repositoryId,
        String filePath,
        String language,
        int startLine,
        int endLine,
        String content,
        String contentHash,
        Map<String, Object> metadata,
        double[] embedding
) {
}
