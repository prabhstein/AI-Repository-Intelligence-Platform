package com.prabhstein.airepo.indexing;

import com.prabhstein.airepo.embedding.EmbeddingClient;
import com.prabhstein.airepo.repo.GitCloneService;
import com.prabhstein.airepo.repo.RepositoryJdbcRepository;
import com.prabhstein.airepo.repo.RepositoryRecord;
import com.prabhstein.airepo.repo.RepositoryStatus;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class IndexingService {
    private static final Logger log = LoggerFactory.getLogger(IndexingService.class);
    private final RepositoryJdbcRepository repositories;
    private final GitCloneService gitCloneService;
    private final FileScanner fileScanner;
    private final SemanticChunker chunker;
    private final EmbeddingClient embeddingClient;
    private final CodeChunkJdbcRepository chunks;
    private final ArchitectureAnalyzer architectureAnalyzer;
    private final MeterRegistry meterRegistry;
    private final Tracer tracer;

    public IndexingService(
            RepositoryJdbcRepository repositories,
            GitCloneService gitCloneService,
            FileScanner fileScanner,
            SemanticChunker chunker,
            EmbeddingClient embeddingClient,
            CodeChunkJdbcRepository chunks,
            ArchitectureAnalyzer architectureAnalyzer,
            MeterRegistry meterRegistry,
            Tracer tracer) {
        this.repositories = repositories;
        this.gitCloneService = gitCloneService;
        this.fileScanner = fileScanner;
        this.chunker = chunker;
        this.embeddingClient = embeddingClient;
        this.chunks = chunks;
        this.architectureAnalyzer = architectureAnalyzer;
        this.meterRegistry = meterRegistry;
        this.tracer = tracer;
    }

    @Async
    public void indexAsync(RepositoryRecord repository) {
        index(repository);
    }

    public void index(RepositoryRecord repository) {
        var span = tracer.spanBuilder("repository.index").startSpan();
        long start = System.nanoTime();
        repositories.markIndexingStarted(repository.id());
        try (var ignored = span.makeCurrent()) {
            Path path = gitCloneService.cloneOrRefresh(repository.id(), repository.remoteUrl());
            long bytes = fileScanner.repositorySize(path);
            chunks.deleteByRepositoryId(repository.id());
            architectureAnalyzer.deleteByRepository(repository.id());
            List<SourceFile> files = fileScanner.scan(path);
            long chunkCount = 0;
            for (SourceFile file : files) {
                String content = Files.readString(file.absolutePath(), StandardCharsets.UTF_8);
                List<CodeChunk> fileChunks = chunker.chunk(repository.id(), file, content);
                for (CodeChunk chunk : fileChunks) {
                    double[] embedding = embeddingClient.embed(chunk.content());
                    chunks.save(chunk, embedding);
                    chunkCount++;
                }
                architectureAnalyzer.inspect(repository.id(), file, content);
            }
            repositories.markIndexed(repository.id(), bytes, chunkCount);
            meterRegistry.counter("repository.indexed").increment();
            meterRegistry.summary("repository.size.bytes").record(bytes);
            meterRegistry.summary("repository.chunk.count").record(chunkCount);
            log.info("repository_indexed repositoryId={} files={} chunks={} bytes={}", repository.id(), files.size(), chunkCount, bytes);
        } catch (Exception ex) {
            repositories.markStatus(repository.id(), RepositoryStatus.FAILED, ex.getMessage());
            log.error("repository_index_failed repositoryId={}", repository.id(), ex);
        } finally {
            meterRegistry.timer("repository.index.duration").record(Duration.ofNanos(System.nanoTime() - start));
            span.end();
        }
    }
}
