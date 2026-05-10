package com.prabhstein.airepo.search;

import java.util.UUID;

public record SearchResult(
        UUID chunkId,
        String filePath,
        String language,
        int startLine,
        int endLine,
        String content,
        double score
) {
}
