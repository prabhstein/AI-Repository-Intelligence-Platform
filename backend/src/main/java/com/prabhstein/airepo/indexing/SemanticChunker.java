package com.prabhstein.airepo.indexing;

import com.prabhstein.airepo.config.AppProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class SemanticChunker {
    private final AppProperties properties;

    public SemanticChunker(AppProperties properties) {
        this.properties = properties;
    }

    public List<CodeChunk> chunk(UUID repositoryId, SourceFile file, String content) {
        List<String> lines = content.lines().toList();
        if (lines.isEmpty()) {
            return List.of();
        }
        return switch (file.language()) {
            case "java" -> chunkJava(repositoryId, file, lines);
            default -> chunkByWindow(repositoryId, file, lines, Map.of("strategy", "line-window"));
        };
    }

    private List<CodeChunk> chunkJava(UUID repositoryId, SourceFile file, List<String> lines) {
        List<Integer> boundaries = new ArrayList<>();
        boundaries.add(0);
        for (int i = 0; i < lines.size(); i++) {
            String trimmed = lines.get(i).trim();
            if (trimmed.matches(".*\\b(class|interface|enum|record)\\s+\\w+.*")
                    || trimmed.matches("(public|private|protected|static|final|\\s)+.*\\)\\s*\\{")) {
                boundaries.add(i);
            }
        }
        boundaries.add(lines.size());
        List<CodeChunk> chunks = new ArrayList<>();
        for (int i = 0; i < boundaries.size() - 1; i++) {
            int start = boundaries.get(i);
            int end = boundaries.get(i + 1);
            if (end > start) {
                chunks.add(toChunk(repositoryId, file, lines, start, end, Map.of("strategy", "java-symbol-boundary")));
            }
        }
        return splitOversized(chunks, repositoryId, file, lines);
    }

    private List<CodeChunk> splitOversized(List<CodeChunk> chunks, UUID repositoryId, SourceFile file, List<String> lines) {
        int target = properties.indexing().chunkTargetLines();
        if (chunks.stream().noneMatch(chunk -> chunk.endLine() - chunk.startLine() + 1 > target * 2)) {
            return chunks;
        }
        List<CodeChunk> result = new ArrayList<>();
        for (CodeChunk chunk : chunks) {
            if (chunk.endLine() - chunk.startLine() + 1 > target * 2) {
                result.addAll(chunkByWindow(repositoryId, file, lines.subList(chunk.startLine() - 1, chunk.endLine()),
                        Map.of("strategy", "java-window-fallback", "parentStartLine", chunk.startLine())));
            } else {
                result.add(chunk);
            }
        }
        return result;
    }

    private List<CodeChunk> chunkByWindow(UUID repositoryId, SourceFile file, List<String> lines, Map<String, Object> metadata) {
        int target = properties.indexing().chunkTargetLines();
        int overlap = Math.min(properties.indexing().chunkOverlapLines(), target / 2);
        List<CodeChunk> chunks = new ArrayList<>();
        for (int start = 0; start < lines.size(); start += Math.max(1, target - overlap)) {
            int end = Math.min(lines.size(), start + target);
            chunks.add(toChunk(repositoryId, file, lines, start, end, metadata));
            if (end == lines.size()) {
                break;
            }
        }
        return chunks;
    }

    private CodeChunk toChunk(UUID repositoryId, SourceFile file, List<String> lines, int startInclusive, int endExclusive, Map<String, Object> metadata) {
        String content = String.join("\n", lines.subList(startInclusive, endExclusive));
        return new CodeChunk(
                UUID.randomUUID(),
                repositoryId,
                file.relativePath(),
                file.language(),
                startInclusive + 1,
                endExclusive,
                content,
                sha256(content),
                metadata,
                null);
    }

    private String sha256(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
