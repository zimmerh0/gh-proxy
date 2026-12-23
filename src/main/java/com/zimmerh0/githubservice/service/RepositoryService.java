package com.zimmerh0.githubservice.service;

import com.zimmerh0.githubservice.client.GitHubClient;
import com.zimmerh0.githubservice.client.GitHubFallbackFactory;
import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import com.zimmerh0.githubservice.dto.SaveRepositoryResult;
import com.zimmerh0.githubservice.mapper.RepositoryMapper;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RepositoryService {

    private final GitHubClient gitHubClient;
    private final GitHubFallbackFactory gitHubFallbackFactory;
    private final LocalRepositoryService localRepositoryService;
    private final RepositoryMapper repositoryMapper;

    public RepositoryDetailsDto getRepository(String owner, String repositoryName) {
        GitHubRepositoryResponse response = fetchRepositoryWithFallback(owner, repositoryName);
        return repositoryMapper.toDto(response);
    }

    public SaveRepositoryResult saveRepository(String owner, String repositoryName) {
        GitHubRepositoryResponse response = gitHubClient.getRepository(owner, repositoryName);
        return localRepositoryService.saveRepository(response);
    }

    private GitHubRepositoryResponse fetchRepositoryWithFallback(String owner, String repositoryName) {
        try {
            return gitHubClient.getRepository(owner, repositoryName);
        } catch (FeignException exception) {
            return gitHubFallbackFactory.create(exception).getRepository(owner, repositoryName);
        }
    }
}
