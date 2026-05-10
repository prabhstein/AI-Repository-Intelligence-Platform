package com.prabhstein.airepo.indexing;

import com.prabhstein.airepo.config.AppProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

@Component
class FileScanner {
    private static final Set<String> IGNORED_DIRS = Set.of(".git", "target", "build", "node_modules", ".idea", ".gradle", "dist");
    private static final Map<String, String> LANGUAGES = Map.of(
            ".java", "java",
            ".yml", "yaml",
            ".yaml", "yaml",
            ".md", "markdown",
            ".json", "json",
            ".properties", "properties");

    private final AppProperties properties;

    FileScanner(AppProperties properties) {
        this.properties = properties;
    }

    List<SourceFile> scan(Path repositoryPath) throws IOException {
        Path root = repositoryPath.toAbsolutePath().normalize();
        try (Stream<Path> paths = Files.walk(root)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> isInside(root, path))
                    .filter(path -> !containsIgnoredDirectory(root, path))
                    .filter(path -> !isBinary(path))
                    .filter(path -> language(path) != null)
                    .filter(path -> size(path) <= properties.indexing().maxFileBytes())
                    .map(path -> new SourceFile(path, root.relativize(path).toString(), language(path), size(path)))
                    .toList();
        }
    }

    long repositorySize(Path repositoryPath) throws IOException {
        try (Stream<Path> paths = Files.walk(repositoryPath)) {
            return paths.filter(Files::isRegularFile).mapToLong(this::size).sum();
        }
    }

    private boolean isInside(Path root, Path path) {
        return path.toAbsolutePath().normalize().startsWith(root);
    }

    private boolean containsIgnoredDirectory(Path root, Path path) {
        Path relative = root.relativize(path);
        for (Path part : relative) {
            if (IGNORED_DIRS.contains(part.toString())) {
                return true;
            }
        }
        return false;
    }

    private String language(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        return LANGUAGES.entrySet().stream()
                .filter(entry -> fileName.endsWith(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private long size(Path path) {
        try {
            return Files.size(path);
        } catch (IOException ex) {
            return Long.MAX_VALUE;
        }
    }

    private boolean isBinary(Path path) {
        try {
            byte[] bytes = Files.readAllBytes(path);
            for (byte value : bytes) {
                if (value == 0) {
                    return true;
                }
            }
            return false;
        } catch (IOException ex) {
            return true;
        }
    }
}
