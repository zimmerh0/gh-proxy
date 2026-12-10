package com.zimmerh0.githubservice.model;

import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "repositories")
@Getter
@NoArgsConstructor
public class RepositoryDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String repositoryKey;

    @Column(nullable = false)
    private String fullName;

    @Column(length = 4000)
    private String description;

    private String cloneUrl;
    private int stars;
    private Instant createdAt;

    public void update(GitHubRepositoryResponse response) {
        repositoryKey = response.fullName().toLowerCase(Locale.ROOT);
        fullName = response.fullName();
        description = response.description();
        cloneUrl = response.cloneUrl();
        stars = response.stars();
        createdAt = response.createdAt();
    }
}
