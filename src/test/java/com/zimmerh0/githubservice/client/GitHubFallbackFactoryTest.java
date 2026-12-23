package com.zimmerh0.githubservice.client;

import com.zimmerh0.githubservice.exception.GitHubUnavailableException;
import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GitHubFallbackFactoryTest {

    private final GitHubFallbackFactory factory = new GitHubFallbackFactory();

    @Test
    void getRepository_NotFound_PreservesNotFoundException() {
        //given
        FeignException original = gitHubError(404);
        GitHubClient fallback = factory.create(original);

        //when
        FeignException.NotFound exception = assertThrows(FeignException.NotFound.class,
                () -> fallback.getRepository("octocat", "missing"));

        //then
        assertSame(original, exception);
    }

    @ParameterizedTest
    @ValueSource(ints = {502, 503, 504})
    void getRepository_RetryExhausted_ReturnsDefaultRepository(int status) {
        //given
        var original = gitHubError(status);
        var cause = new RetryableException(status, original.getMessage(), Request.HttpMethod.GET,
                original, (Long) null, original.request());
        GitHubClient fallback = factory.create(cause);

        //when
        var result = fallback.getRepository("spring-projects", "spring-boot");

        //then
        assertEquals("spring-projects/spring-boot", result.fullName());
        assertEquals("Repository temporarily unavailable", result.description());
        assertNull(result.cloneUrl());
        assertEquals(0, result.stars());
        assertNull(result.createdAt());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 403, 429, 500, 501})
    void getRepository_GitHubError_ThrowsOwnExceptionWithOriginalCause(int status) {
        //given
        FeignException original = gitHubError(status);
        GitHubClient fallback = factory.create(original);

        //when
        GitHubUnavailableException exception = assertThrows(GitHubUnavailableException.class,
                () -> fallback.getRepository("octocat", "Hello-World"));

        //then
        assertEquals("Unable to retrieve repository from GitHub", exception.getMessage());
        assertSame(original, exception.getCause());
    }

    @Test
    void getRepository_UnexpectedFailure_ThrowsOwnExceptionWithOriginalCause() {
        //given
        RuntimeException original = new RuntimeException("Internal details");
        GitHubClient fallback = factory.create(original);

        //when
        GitHubUnavailableException exception = assertThrows(GitHubUnavailableException.class,
                () -> fallback.getRepository("octocat", "Hello-World"));

        //then
        assertSame(original, exception.getCause());
        assertEquals("Unable to retrieve repository from GitHub", exception.getMessage());
    }

    private FeignException gitHubError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "http://github.test/repos/octocat/Hello-World",
                Map.of(), new byte[0], StandardCharsets.UTF_8, null);
        Response response = Response.builder().request(request).status(status).reason("GitHub error")
                .headers(Map.of()).body("Internal details", StandardCharsets.UTF_8).build();
        return FeignException.errorStatus("GitHubClient#getRepository", response);
    }
}
