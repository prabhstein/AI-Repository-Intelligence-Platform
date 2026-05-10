package com.prabhstein.airepo.repo;

import com.prabhstein.airepo.indexing.ArchitectureAnalyzer;
import com.prabhstein.airepo.indexing.ArchitectureComponent;
import com.prabhstein.airepo.indexing.IndexingService;
import com.prabhstein.airepo.repo.dto.CreateRepositoryRequest;
import com.prabhstein.airepo.repo.dto.RepositoryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/repositories")
class RepositoryController {
    private final RepositoryService repositoryService;
    private final IndexingService indexingService;
    private final ArchitectureAnalyzer architectureAnalyzer;

    RepositoryController(RepositoryService repositoryService, IndexingService indexingService, ArchitectureAnalyzer architectureAnalyzer) {
        this.repositoryService = repositoryService;
        this.indexingService = indexingService;
        this.architectureAnalyzer = architectureAnalyzer;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RepositoryResponse create(@Valid @RequestBody CreateRepositoryRequest request) {
        return RepositoryResponse.from(repositoryService.create(request.remoteUrl()));
    }

    @GetMapping
    List<RepositoryResponse> list() {
        return repositoryService.list().stream().map(RepositoryResponse::from).toList();
    }

    @GetMapping("/{repositoryId}")
    RepositoryResponse get(@PathVariable UUID repositoryId) {
        return RepositoryResponse.from(repositoryService.get(repositoryId));
    }

    @PostMapping("/{repositoryId}/index")
    @ResponseStatus(HttpStatus.ACCEPTED)
    RepositoryResponse triggerIndex(@PathVariable UUID repositoryId) {
        RepositoryRecord repository = repositoryService.get(repositoryId);
        indexingService.indexAsync(repository);
        return RepositoryResponse.from(repository);
    }

    @GetMapping("/{repositoryId}/indexing-status")
    RepositoryResponse indexingStatus(@PathVariable UUID repositoryId) {
        return RepositoryResponse.from(repositoryService.get(repositoryId));
    }

    @GetMapping("/{repositoryId}/architecture")
    List<ArchitectureComponent> architecture(@PathVariable UUID repositoryId) {
        repositoryService.get(repositoryId);
        return architectureAnalyzer.findByRepository(repositoryId);
    }
}
