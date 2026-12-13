package com.zimmerh0.githubservice.controller;

import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import com.zimmerh0.githubservice.dto.SaveRepositoryResult;
import com.zimmerh0.githubservice.service.RepositoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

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

    @PostMapping("/{owner}/{repository-name}")
    public ResponseEntity<RepositoryDetailsDto> saveRepository(
            @PathVariable("owner") String owner,
            @PathVariable("repository-name") String repositoryName) {
        SaveRepositoryResult result = repositoryService.saveRepository(owner, repositoryName);
        if (result.created()) {
            URI location = URI.create("/local/repositories/" + result.details().fullName());
            return ResponseEntity.created(location).body(result.details());
        }
        return ResponseEntity.ok(result.details());
    }
}
