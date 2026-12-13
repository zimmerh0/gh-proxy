package com.zimmerh0.githubservice.repository;

import com.zimmerh0.githubservice.model.RepositoryDetails;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepositoryDetailsRepository extends JpaRepository<RepositoryDetails, Long> {

    Optional<RepositoryDetails> findByRepositoryKey(String repositoryKey);
}
