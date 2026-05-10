package com.prabhstein.airepo.repo.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateRepositoryRequest(@NotBlank String remoteUrl) {
}
