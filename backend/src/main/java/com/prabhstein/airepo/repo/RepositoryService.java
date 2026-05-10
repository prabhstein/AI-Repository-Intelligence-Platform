package com.prabhstein.airepo.repo;

import com.prabhstein.airepo.common.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RepositoryService {
    private final RepositoryJdbcRepository repositories;
    private final GitUrlValidator validator;
    private final GitCloneService gitCloneService;

    public RepositoryService(RepositoryJdbcRepository repositories, GitUrlValidator validator, GitCloneService gitCloneService) {
        this.repositories = repositories;
        this.validator = validator;
        this.gitCloneService = gitCloneService;
    }

    public RepositoryRecord create(String remoteUrl) {
        String validated = validator.validate(remoteUrl);
        UUID id = UUID.randomUUID();
        String name = repositoryName(validated);
        RepositoryRecord repository = repositories.insert(id, name, validated, id.toString());
        repositories.markStatus(id, RepositoryStatus.CLONING, null);
        try {
            gitCloneService.cloneOrRefresh(id, validated);
            repositories.markStatus(id, RepositoryStatus.CLONED, null);
        } catch (RuntimeException ex) {
            repositories.markStatus(id, RepositoryStatus.FAILED, ex.getMessage());
            throw ex;
        }
        return get(id);
    }

    public List<RepositoryRecord> list() {
        return repositories.findAll();
    }

    public RepositoryRecord get(UUID id) {
        return repositories.findById(id).orElseThrow(() -> new NotFoundException("Repository not found: " + id));
    }

    private String repositoryName(String remoteUrl) {
        String normalized = remoteUrl.endsWith(".git") ? remoteUrl.substring(0, remoteUrl.length() - 4) : remoteUrl;
        int slash = Math.max(normalized.lastIndexOf('/'), normalized.lastIndexOf(':'));
        return slash >= 0 ? normalized.substring(slash + 1) : normalized;
    }
}
