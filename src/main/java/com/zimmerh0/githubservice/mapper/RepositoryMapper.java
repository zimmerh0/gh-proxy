package com.zimmerh0.githubservice.mapper;

import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import com.zimmerh0.githubservice.model.RepositoryDetails;
import org.springframework.stereotype.Component;

@Component
public class RepositoryMapper {

    public RepositoryDetailsDto toDto(GitHubRepositoryResponse response) {
        return new RepositoryDetailsDto(response.fullName(), response.description(),
                response.cloneUrl(), response.stars(), response.createdAt());
    }

    public RepositoryDetailsDto toDto(RepositoryDetails repository) {
        return new RepositoryDetailsDto(repository.getFullName(), repository.getDescription(),
                repository.getCloneUrl(), repository.getStars(), repository.getCreatedAt());
    }
}
