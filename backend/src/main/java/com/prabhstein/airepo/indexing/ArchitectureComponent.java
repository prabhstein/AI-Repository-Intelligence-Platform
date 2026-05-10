package com.prabhstein.airepo.indexing;

import java.util.Map;
import java.util.UUID;

public record ArchitectureComponent(
        UUID id,
        UUID repositoryId,
        String filePath,
        String componentType,
        String name,
        Map<String, Object> metadata
) {
}
