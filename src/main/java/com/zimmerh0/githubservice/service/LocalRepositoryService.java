package com.zimmerh0.githubservice.service;

import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import com.zimmerh0.githubservice.dto.RepositoryDetailsDto;
import com.zimmerh0.githubservice.dto.SaveRepositoryResult;
import com.zimmerh0.githubservice.exception.LocalRepositoryNotFoundException;
import com.zimmerh0.githubservice.mapper.RepositoryMapper;
import com.zimmerh0.githubservice.model.RepositoryDetails;
import com.zimmerh0.githubservice.repository.RepositoryDetailsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class LocalRepositoryService {

    private final RepositoryDetailsRepository repositoryDetailsRepository;
    private final RepositoryMapper repositoryMapper;

    @Transactional
    public SaveRepositoryResult saveRepository(GitHubRepositoryResponse response) {
        String key = response.fullName().toLowerCase(Locale.ROOT);
        RepositoryDetails repository = repositoryDetailsRepository.findByRepositoryKey(key)
                .orElseGet(RepositoryDetails::new);
        boolean created = repository.getId() == null;
        repository.update(response);
        RepositoryDetails saved = repositoryDetailsRepository.save(repository);
        return new SaveRepositoryResult(repositoryMapper.toDto(saved), created);
    }

    @Transactional(readOnly = true)
    public RepositoryDetailsDto getRepository(String owner, String repositoryName) {
        String fullName = owner + "/" + repositoryName;
        String key = fullName.toLowerCase(Locale.ROOT);
        RepositoryDetails repository = repositoryDetailsRepository.findByRepositoryKey(key)
                .orElseThrow(() -> new LocalRepositoryNotFoundException(fullName));
        return repositoryMapper.toDto(repository);
    }
}
