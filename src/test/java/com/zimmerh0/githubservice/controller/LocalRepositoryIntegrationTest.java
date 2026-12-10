package com.zimmerh0.githubservice.controller;

import com.zimmerh0.githubservice.client.GitHubClient;
import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import com.zimmerh0.githubservice.repository.RepositoryDetailsRepository;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:github-local-tests;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
@Sql("/sql/reset.sql")
class LocalRepositoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RepositoryDetailsRepository repositoryDetailsRepository;
    @MockitoBean
    private GitHubClient gitHubClient;

    @Test
    void saveRepository_NewRepository_CreatesLocalRecordAndLocation() throws Exception {
        //given
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenAnswer(invocation -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            return repository("Original description", 12);
        });

        //when + then
        mockMvc.perform(post("/repositories/octocat/Hello-World"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/local/repositories/octocat/Hello-World"))
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.createdAt").value("2011-01-26T19:01:12Z"));
        assertEquals(1, repositoryDetailsRepository.count());
        clearInvocations(gitHubClient);
        mockMvc.perform(get("/local/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.description").value("Original description"))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/octocat/Hello-World.git"))
                .andExpect(jsonPath("$.stars").value(12))
                .andExpect(jsonPath("$.createdAt").value("2011-01-26T19:01:12Z"));
        verifyNoInteractions(gitHubClient);
    }

    @Test
    void saveRepository_ExistingRepositoryWithDifferentCase_UpdatesSameRecord() throws Exception {
        //given
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenReturn(repository("Original", 12));
        mockMvc.perform(post("/repositories/octocat/Hello-World")).andExpect(status().isCreated());
        Long originalId = repositoryDetailsRepository.findByRepositoryKey("octocat/hello-world").orElseThrow().getId();
        when(gitHubClient.getRepository("OCTOCAT", "HELLO-WORLD")).thenReturn(repository("Updated", 25));

        //when + then
        mockMvc.perform(post("/repositories/OCTOCAT/HELLO-WORLD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stars").value(25));
        assertEquals(1, repositoryDetailsRepository.count());
        assertEquals(originalId, repositoryDetailsRepository.findByRepositoryKey("octocat/hello-world").orElseThrow().getId());
        clearInvocations(gitHubClient);
        mockMvc.perform(get("/local/repositories/OCTOCAT/HELLO-WORLD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated"))
                .andExpect(jsonPath("$.stars").value(25));
        verifyNoInteractions(gitHubClient);
    }

    @Test
    void getLocalRepository_NotSaved_ReturnsNotFoundWithoutGitHubCall() throws Exception {
        //when + then
        mockMvc.perform(get("/local/repositories/octocat/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Repository not saved locally: octocat/missing"));
        verifyNoInteractions(gitHubClient);
    }

    @Test
    void saveRepository_GitHubRepositoryMissing_DoesNotCreateLocalRecord() throws Exception {
        //given
        when(gitHubClient.getRepository("octocat", "missing")).thenThrow(gitHubError(404));

        //when + then
        mockMvc.perform(post("/repositories/octocat/missing"))
                .andExpect(status().isNotFound());
        assertEquals(0, repositoryDetailsRepository.count());
    }

    @Test
    void saveRepository_GitHubUnavailable_DoesNotCreateLocalRecord() throws Exception {
        //given
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenThrow(gitHubError(500));

        //when + then
        mockMvc.perform(post("/repositories/octocat/Hello-World"))
                .andExpect(status().isBadGateway());
        assertEquals(0, repositoryDetailsRepository.count());
    }

    @Test
    void saveRepository_LongDescription_PreservesWholeDescription() throws Exception {
        //given
        String description = "A".repeat(350);
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenReturn(repository(description, 12));

        //when + then
        mockMvc.perform(post("/repositories/octocat/Hello-World")).andExpect(status().isCreated());
        mockMvc.perform(get("/local/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value(description));
    }

    @Test
    void saveRepository_NullDescription_PreservesNull() throws Exception {
        //given
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenReturn(repository(null, 0));

        //when + then
        mockMvc.perform(post("/repositories/octocat/Hello-World")).andExpect(status().isCreated());
        mockMvc.perform(get("/local/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").hasJsonPath())
                .andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.stars").value(0));
    }

    private GitHubRepositoryResponse repository(String description, int stars) {
        return new GitHubRepositoryResponse("octocat/Hello-World", description,
                "https://github.com/octocat/Hello-World.git", stars, Instant.parse("2011-01-26T19:01:12Z"));
    }

    private FeignException gitHubError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "https://api.github.com/repos/octocat/Hello-World",
                Map.of(), new byte[0], StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("GitHubClient#getRepository", Response.builder().request(request)
                .status(status).reason("GitHub error").headers(Map.of()).build());
    }
}
