package com.prabhstein.airepo.search;

import com.prabhstein.airepo.embedding.EmbeddingClient;
import com.prabhstein.airepo.indexing.CodeChunkJdbcRepository;
import com.prabhstein.airepo.repo.RepositoryService;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.Tracer;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class SearchService {
    private final RepositoryService repositoryService;
    private final EmbeddingClient embeddingClient;
    private final CodeChunkJdbcRepository chunks;
    private final MeterRegistry meterRegistry;
    private final Tracer tracer;

    public SearchService(RepositoryService repositoryService, EmbeddingClient embeddingClient, CodeChunkJdbcRepository chunks, MeterRegistry meterRegistry, Tracer tracer) {
        this.repositoryService = repositoryService;
        this.embeddingClient = embeddingClient;
        this.chunks = chunks;
        this.meterRegistry = meterRegistry;
        this.tracer = tracer;
    }

    public List<SearchResult> search(UUID repositoryId, String query, int topK) {
        repositoryService.get(repositoryId);
        var span = tracer.spanBuilder("repository.search").startSpan();
        long start = System.nanoTime();
        try (var ignored = span.makeCurrent()) {
            double[] embedding = embeddingClient.embed(query);
            return chunks.search(repositoryId, embedding, topK);
        } finally {
            meterRegistry.timer("search.latency").record(Duration.ofNanos(System.nanoTime() - start));
            span.end();
        }
    }
}
