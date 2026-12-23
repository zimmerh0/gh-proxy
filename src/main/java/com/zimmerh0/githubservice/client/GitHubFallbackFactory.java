package com.zimmerh0.githubservice.client;

import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import com.zimmerh0.githubservice.exception.GitHubUnavailableException;
import feign.FeignException;
import feign.RetryableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class GitHubFallbackFactory implements FallbackFactory<GitHubClient> {

    @Override
    public GitHubClient create(Throwable cause) {
        return (owner, repositoryName) -> {
            if (cause instanceof FeignException.NotFound notFound) {
                throw notFound;
            }
            log.warn("GitHub fallback triggered by {}", cause.getClass().getSimpleName());
            if (cause instanceof RetryableException) {
                return new GitHubRepositoryResponse(owner + "/" + repositoryName,
                        "Repository temporarily unavailable", null, 0, null);
            }
            throw new GitHubUnavailableException(cause);
        };
    }
}
