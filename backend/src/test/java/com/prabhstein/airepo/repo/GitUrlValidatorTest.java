package com.prabhstein.airepo.repo;

import com.prabhstein.airepo.common.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitUrlValidatorTest {
    private final GitUrlValidator validator = new GitUrlValidator();

    @Test
    void acceptsGithubHttpsUrls() {
        assertThat(validator.validate("https://github.com/org/repo.git"))
                .isEqualTo("https://github.com/org/repo.git");
    }

    @Test
    void acceptsGithubSshUrls() {
        assertThat(validator.validate("git@github.com:org/repo.git"))
                .isEqualTo("git@github.com:org/repo.git");
    }

    @Test
    void rejectsNonGithubUrls() {
        assertThatThrownBy(() -> validator.validate("https://example.com/org/repo.git"))
                .isInstanceOf(BadRequestException.class);
    }
}
