package com.zimmerh0.githubservice.controller;

import com.zimmerh0.githubservice.client.GitHubClient;
import com.zimmerh0.githubservice.dto.GitHubRepositoryResponse;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:github-remote-tests;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
class RepositoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private GitHubClient gitHubClient;

    @Test
    void getRepository_GitHubResponse_ReturnsExactlyRequiredFields() throws Exception {
        //given
        GitHubRepositoryResponse repository;
        try (var input = new ClassPathResource("github/repository.json").getInputStream()) {
            repository = objectMapper.readValue(input, GitHubRepositoryResponse.class);
        }
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenReturn(repository);

        //when + then
        mockMvc.perform(get("/repositories/{owner}/{repository-name}", "octocat", "Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.description").value("Example repository"))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/octocat/Hello-World.git"))
                .andExpect(jsonPath("$.stars").value(12))
                .andExpect(jsonPath("$.createdAt").value("2011-01-26T19:01:12Z"));
        verify(gitHubClient).getRepository("octocat", "Hello-World");
    }

    @Test
    void getRepository_NullDescription_ReturnsDescriptionAsNull() throws Exception {
        //given
        var repository = new GitHubRepositoryResponse("octocat/Hello-World", null,
                "https://github.com/octocat/Hello-World.git", 0, Instant.parse("2011-01-26T19:01:12Z"));
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenReturn(repository);

        //when + then
        mockMvc.perform(get("/repositories/{owner}/{repository-name}", "octocat", "Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.description").hasJsonPath())
                .andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.stars").value(0));
    }

    @Test
    void getRepository_RepositoryMissing_ReturnsNotFound() throws Exception {
        //given
        when(gitHubClient.getRepository("octocat", "missing")).thenThrow(gitHubError(404));

        //when + then
        mockMvc.perform(get("/repositories/{owner}/{repository-name}", "octocat", "missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Repository not found"));
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 429, 500, 501})
    void getRepository_NonRetryableError_ReturnsBadGatewayWithoutUpstreamDetails(int upstreamStatus) throws Exception {
        //given
        when(gitHubClient.getRepository("octocat", "Hello-World")).thenThrow(gitHubError(upstreamStatus));

        //when + then
        mockMvc.perform(get("/repositories/{owner}/{repository-name}", "octocat", "Hello-World"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$.message").value("Unable to retrieve repository from GitHub"));
    }

    private FeignException gitHubError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "https://api.github.com/repos/octocat/Hello-World",
                Map.of(), new byte[0], StandardCharsets.UTF_8, null);
        Response response = Response.builder().request(request).status(status).reason("GitHub error")
                .headers(Map.of()).body("Internal upstream details", StandardCharsets.UTF_8).build();
        return FeignException.errorStatus("GitHubClient#getRepository", response);
    }
}
