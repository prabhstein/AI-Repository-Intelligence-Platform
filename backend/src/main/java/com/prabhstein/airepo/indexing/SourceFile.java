package com.prabhstein.airepo.indexing;

import java.nio.file.Path;

public record SourceFile(Path absolutePath, String relativePath, String language, long sizeBytes) {
}
