package com.zimmerh0.githubservice.client;

import com.zimmerh0.githubservice.config.GitHubFeignConfig;
import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "github", url = "${github.api.url}", configuration = GitHubFeignConfig.class)
public interface GitHubClient {

    @GetMapping(value = "/repos/{owner}/{repositoryName}", headers = {
            "Accept=application/vnd.github+json",
            "User-Agent=github-service"
    })
    GitHubRepositoryResponse getRepository(
            @PathVariable("owner") String owner,
            @PathVariable("repositoryName") String repositoryName);
}
