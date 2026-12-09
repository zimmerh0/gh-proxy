package com.zimmerh0.githubservice.dto;

import java.time.Instant;

public record RepositoryDetailsDto(
        String fullName,
        String description,
        String cloneUrl,
        int stars,
        Instant createdAt
) {
}
