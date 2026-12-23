package com.zimmerh0.githubservice.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.zimmerh0.githubservice.service.RepositoryService;
import feign.FeignException;
import feign.RetryableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:github-wiremock")
@EnableWireMock(@ConfigureWireMock(
        name = "github", filesUnderClasspath = "wiremock/github",
        baseUrlProperties = "github.api.url"))
class GithubClientWireMockTest {

    private static final String PATH = "/repos/octocat/Hello-World";

    @InjectWireMock("github")
    private WireMockServer wireMockServer;
    @Autowired
    private GitHubClient gitHubClient;
    @Autowired
    private RepositoryService repositoryService;

    @BeforeEach
    void reset() {
        wireMockServer.resetAll();
    }

    @Test
    void getRepository_Success_ReturnsRepository() {
        //given
        wireMockServer.stubFor(get(urlEqualTo(PATH)).willReturn(repositoryResponse()));

        //when
        var result = gitHubClient.getRepository("octocat", "Hello-World");

        //then
        assertEquals("octocat/Hello-World", result.fullName());
        assertEquals("This your first repo!", result.description());
        assertEquals("https://github.com/octocat/Hello-World.git", result.cloneUrl());
        assertEquals(80, result.stars());
        assertEquals(Instant.parse("2011-01-26T19:01:12Z"), result.createdAt());
        wireMockServer.verify(1, getRequestedFor(urlEqualTo(PATH)));
    }

    @Test
    void getRepository_NotFound_DoesNotRetry() {
        //given
        wireMockServer.stubFor(get(urlEqualTo(PATH)).willReturn(aResponse().withStatus(404)));

        //when + then
        assertThrows(FeignException.NotFound.class, () -> gitHubClient.getRepository("octocat", "Hello-World"));
        wireMockServer.verify(1, getRequestedFor(urlEqualTo(PATH)));
    }

    @Test
    void getRepository_TemporaryFailure_SucceedsOnLastAttempt() {
        //given
        wireMockServer.stubFor(get(urlEqualTo(PATH)).inScenario("retry")
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(503)).willSetStateTo("second-attempt"));
        wireMockServer.stubFor(get(urlEqualTo(PATH)).inScenario("retry")
                .whenScenarioStateIs("second-attempt")
                .willReturn(aResponse().withStatus(503)).willSetStateTo("third-attempt"));
        wireMockServer.stubFor(get(urlEqualTo(PATH)).inScenario("retry")
                .whenScenarioStateIs("third-attempt").willReturn(repositoryResponse()));

        //when
        var result = gitHubClient.getRepository("octocat", "Hello-World");

        //then
        assertEquals("octocat/Hello-World", result.fullName());
        wireMockServer.verify(3, getRequestedFor(urlEqualTo(PATH)));
    }

    @ParameterizedTest
    @ValueSource(ints = {502, 503, 504})
    void getRepository_PersistentFailure_StopsAfterThreeAttempts(int upstreamStatus) {
        //given
        wireMockServer.stubFor(get(urlEqualTo(PATH)).willReturn(aResponse().withStatus(upstreamStatus)));

        //when
        var exception = assertThrows(RetryableException.class, () -> gitHubClient.getRepository("octocat", "Hello-World"));

        //then
        assertEquals(upstreamStatus, exception.status());
        wireMockServer.verify(3, getRequestedFor(urlEqualTo(PATH)));
    }

    @Test
    void getRepository_RetryExhausted_ReturnsDefaultRepository() {
        //given
        wireMockServer.stubFor(get(urlEqualTo(PATH)).willReturn(aResponse().withStatus(503)));

        //when
        var result = repositoryService.getRepository("octocat", "Hello-World");

        //then
        assertEquals("octocat/Hello-World", result.fullName());
        assertEquals("Repository temporarily unavailable", result.description());
        assertNull(result.cloneUrl());
        assertEquals(0, result.stars());
        assertNull(result.createdAt());
        wireMockServer.verify(3, getRequestedFor(urlEqualTo(PATH)));
    }

    private ResponseDefinitionBuilder repositoryResponse() {
        return aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBodyFile("repos/hello-world.json");
    }
}
