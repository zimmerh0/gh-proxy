package com.zimmerh0.githubservice.controller;

import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import com.zimmerh0.githubservice.service.RepositoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/repositories")
@RequiredArgsConstructor
public class RepositoryController {

    private final RepositoryService repositoryService;

    @GetMapping("/{owner}/{repository-name}")
    public RepositoryDetailsDto getRepository(
            @PathVariable("owner") String owner,
            @PathVariable("repository-name") String repositoryName) {
        return repositoryService.getRepository(owner, repositoryName);
    }
}
