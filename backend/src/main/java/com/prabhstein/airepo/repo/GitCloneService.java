package com.prabhstein.airepo.repo;

import com.prabhstein.airepo.common.BadRequestException;
import com.prabhstein.airepo.config.AppProperties;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class GitCloneService {
    private static final Logger log = LoggerFactory.getLogger(GitCloneService.class);
    private final AppProperties properties;
    private final MeterRegistry meterRegistry;
    private final Tracer tracer;

    public GitCloneService(AppProperties properties, MeterRegistry meterRegistry, Tracer tracer) {
        this.properties = properties;
        this.meterRegistry = meterRegistry;
        this.tracer = tracer;
    }

    public Path cloneOrRefresh(UUID repositoryId, String remoteUrl) {
        var span = tracer.spanBuilder("repository.clone").startSpan();
        long start = System.nanoTime();
        try (var ignored = span.makeCurrent()) {
            Path workspaceRoot = workspaceRoot();
            Path repoPath = workspaceRoot.resolve(repositoryId.toString()).normalize();
            if (!repoPath.startsWith(workspaceRoot)) {
                throw new BadRequestException("Invalid repository workspace path");
            }
            Files.createDirectories(workspaceRoot);
            if (Files.exists(repoPath.resolve(".git"))) {
                run(repoPath, List.of("git", "fetch", "--all", "--prune"));
                run(repoPath, List.of("git", "pull", "--ff-only"));
                return repoPath;
            }
            run(workspaceRoot, List.of("git", "clone", "--depth", "1", remoteUrl, repoPath.getFileName().toString()));
            return repoPath;
        } catch (IOException | InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Failed to clone repository", ex);
        } finally {
            meterRegistry.timer("repository.clone.duration").record(Duration.ofNanos(System.nanoTime() - start));
            span.end();
        }
    }

    private Path workspaceRoot() throws IOException {
        return Path.of(properties.workspaceRoot()).toAbsolutePath().normalize();
    }

    private void run(Path cwd, List<String> command) throws IOException, InterruptedException {
        log.info("running_git_command cwd={} command={}", cwd, command);
        Process process = new ProcessBuilder(command)
                .directory(cwd.toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes());
        int exit = process.waitFor();
        if (exit != 0) {
            log.warn("git_command_failed exit={} output={}", exit, output);
            throw new IllegalStateException("Git command failed: " + output);
        }
    }
}
