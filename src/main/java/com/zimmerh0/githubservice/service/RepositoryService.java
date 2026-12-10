package com.zimmerh0.githubservice.service;

import com.zimmerh0.githubservice.client.GitHubClient;
import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import com.zimmerh0.githubservice.dto.SaveRepositoryResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RepositoryService {

    private final GitHubClient gitHubClient;
    private final LocalRepositoryService localRepositoryService;

    public RepositoryDetailsDto getRepository(String owner, String repositoryName) {
        GitHubRepositoryResponse response = gitHubClient.getRepository(owner, repositoryName);
        return new RepositoryDetailsDto(response.fullName(), response.description(),
                response.cloneUrl(), response.stars(), response.createdAt());
    }

    public SaveRepositoryResult saveRepository(String owner, String repositoryName) {
        GitHubRepositoryResponse response = gitHubClient.getRepository(owner, repositoryName);
        return localRepositoryService.saveRepository(response);
    }
}
