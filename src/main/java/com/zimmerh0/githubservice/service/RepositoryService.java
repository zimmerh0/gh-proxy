package com.zimmerh0.githubservice.service;

import com.zimmerh0.githubservice.client.GitHubClient;
import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RepositoryService {

    private final GitHubClient gitHubClient;

    public RepositoryDetailsDto getRepository(String owner, String repositoryName) {
        GitHubRepositoryResponse repository = gitHubClient.getRepository(owner, repositoryName);
        return new RepositoryDetailsDto(repository.fullName(), repository.description(),
                repository.cloneUrl(), repository.stars(), repository.createdAt());
    }
}
