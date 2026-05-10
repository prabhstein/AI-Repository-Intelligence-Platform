package com.prabhstein.airepo.indexing;

import com.prabhstein.airepo.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SemanticChunkerTest {
    private final SemanticChunker chunker = new SemanticChunker(new AppProperties(
            "./storage/repositories",
            100_000_000,
            new AppProperties.Indexing(250_000, 20, 4),
            new AppProperties.OpenAi("test", "text-embedding-3-small", "gpt-4o-mini", "https://api.openai.com/v1", 60)));

    @Test
    void chunksJavaBySymbolBoundaries() {
        SourceFile file = new SourceFile(Path.of("Example.java"), "src/main/java/Example.java", "java", 100);
        String content = """
                package demo;

                @RestController
                class ExampleController {
                  @GetMapping("/hello")
                  String hello() {
                    return "hi";
                  }
                }

                class Helper {
                  void work() {}
                }
                """;

        var chunks = chunker.chunk(UUID.randomUUID(), file, content);

        assertThat(chunks).isNotEmpty();
        assertThat(chunks).allMatch(chunk -> chunk.filePath().equals("src/main/java/Example.java"));
        assertThat(chunks).anyMatch(chunk -> chunk.content().contains("ExampleController"));
    }
}
