package com.prabhstein.airepo.repo;

import com.prabhstein.airepo.common.BadRequestException;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

@Component
class GitUrlValidator {
    private static final Pattern SSH_GITHUB = Pattern.compile("^git@github\\.com:[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+(\\.git)?$");

    String validate(String remoteUrl) {
        String trimmed = remoteUrl == null ? "" : remoteUrl.trim();
        if (SSH_GITHUB.matcher(trimmed).matches()) {
            return trimmed;
        }
        try {
            URI uri = new URI(trimmed);
            boolean isGithub = "github.com".equalsIgnoreCase(uri.getHost());
            boolean isHttps = "https".equalsIgnoreCase(uri.getScheme());
            boolean hasPath = uri.getPath() != null && uri.getPath().matches("^/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+(\\.git)?$");
            if (isGithub && isHttps && hasPath && uri.getUserInfo() == null) {
                return trimmed;
            }
        } catch (URISyntaxException ignored) {
            // Fall through to one validation error.
        }
        throw new BadRequestException("Only GitHub HTTPS or SSH repository URLs are supported");
    }
}
