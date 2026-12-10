package com.zimmerh0.githubservice.dto;

public record SaveRepositoryResult(
        RepositoryDetailsDto details, boolean created
) {
}
