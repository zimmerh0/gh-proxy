package com.zimmerh0.githubservice.controller;

import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import com.zimmerh0.githubservice.service.LocalRepositoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/local/repositories")
@RequiredArgsConstructor
public class LocalRepositoryController {

    private final LocalRepositoryService localRepositoryService;

    @GetMapping("/{owner}/{repository-name}")
    public RepositoryDetailsDto getRepository(
            @PathVariable("owner") String owner,
            @PathVariable("repository-name") String repositoryName) {
        return localRepositoryService.getRepository(owner, repositoryName);
    }
}
