package com.zimmerh0.githubservice.client;

import com.zimmerh0.githubservice.repository.RepositoryDetailsRepository;
import feign.Client;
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
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:github-retry-tests;DB_CLOSE_ON_EXIT=FALSE",
        "github.api.url=http://github.test"
})
@AutoConfigureMockMvc
@Sql("/sql/reset.sql")
class GitHubClientRetryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RepositoryDetailsRepository repositoryDetailsRepository;
    @MockitoBean
    private Client client;

    @ParameterizedTest
    @ValueSource(ints = {502, 503, 504})
    void getRepository_TemporaryFailureThenSuccess_RetriesAndReturnsRepository(int upstreamStatus) throws Exception {
        //given
        AtomicInteger attempts = new AtomicInteger();
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0),
                attempts.incrementAndGet() == 1 ? upstreamStatus : 200));

        //when + then
        mockMvc.perform(get("/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.stars").value(12));
        verify(client, times(2)).execute(any(), any());
    }

    @ParameterizedTest
    @ValueSource(ints = {502, 503, 504})
    void getRepository_RetryExhausted_ReturnsDefaultRepository(int upstreamStatus) throws Exception {
        //given
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0), upstreamStatus));

        //when + then
        mockMvc.perform(get("/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.description").value("Repository temporarily unavailable"))
                .andExpect(jsonPath("$.cloneUrl").value(nullValue()))
                .andExpect(jsonPath("$.stars").value(0))
                .andExpect(jsonPath("$.createdAt").value(nullValue()));
        verify(client, times(3)).execute(any(), any());
        assertEquals(0, repositoryDetailsRepository.count());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 429, 500, 501})
    void getRepository_OtherErrorEvenWithRetryAfter_DoesNotRetry(int upstreamStatus) throws Exception {
        //given
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0), upstreamStatus)
                .toBuilder().headers(Map.of("Retry-After", List.of("0"))).build());

        //when + then
        mockMvc.perform(get("/repositories/octocat/Hello-World"))
                .andExpect(status().is(upstreamStatus == 404 ? 404 : 502));
        verify(client).execute(any(), any());
    }

    @Test
    void getRepository_ImmediateSuccess_DoesNotRetry() throws Exception {
        //given
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0), 200));

        //when + then
        mockMvc.perform(get("/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Example repository"));
        verify(client).execute(any(), any());
    }

    @Test
    void getRepository_SeparateRequests_EachHasItsOwnAttemptLimit() throws Exception {
        //given
        AtomicInteger attempts = new AtomicInteger();
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0),
                attempts.incrementAndGet() % 3 == 0 ? 200 : 503));

        //when + then
        mockMvc.perform(get("/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stars").value(12));
        mockMvc.perform(get("/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stars").value(12));
        verify(client, times(6)).execute(any(), any());
    }

    @Test
    void getRepository_TemporaryFailureThenNotFound_StopsRetrying() throws Exception {
        //given
        AtomicInteger attempts = new AtomicInteger();
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0),
                attempts.incrementAndGet() == 1 ? 503 : 404));

        //when + then
        mockMvc.perform(get("/repositories/octocat/Hello-World"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Repository not found"));
        verify(client, times(2)).execute(any(), any());
    }

    @Test
    void saveRepository_TemporaryFailureThenSuccess_RetriesGitHubOutsideTransactionAndSavesOnce() throws Exception {
        //given
        AtomicInteger attempts = new AtomicInteger();
        when(client.execute(any(), any())).thenAnswer(invocation -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            Request request = invocation.getArgument(0);
            assertEquals(Request.HttpMethod.GET, request.httpMethod());
            return response(request, attempts.incrementAndGet() == 1 ? 503 : 200);
        });

        //when + then
        mockMvc.perform(post("/repositories/octocat/Hello-World"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"));
        verify(client, times(2)).execute(any(), any());
        assertEquals(1, repositoryDetailsRepository.count());
    }

    @ParameterizedTest
    @ValueSource(ints = {502, 503, 504})
    void saveRepository_PersistentFailure_DoesNotSaveAnything(int upstreamStatus) throws Exception {
        //given
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0), upstreamStatus));

        //when + then
        mockMvc.perform(post("/repositories/octocat/Hello-World"))
                .andExpect(status().isBadGateway());
        verify(client, times(3)).execute(any(), any());
        assertEquals(0, repositoryDetailsRepository.count());
    }

    @Test
    void saveRepository_RetryExhausted_DoesNotOverwriteSavedRepository() throws Exception {
        //given
        AtomicInteger attempts = new AtomicInteger();
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0),
                attempts.incrementAndGet() == 1 ? 200 : 503));
        mockMvc.perform(post("/repositories/octocat/Hello-World")).andExpect(status().isCreated());

        //when + then
        mockMvc.perform(post("/repositories/octocat/Hello-World"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Unable to retrieve repository from GitHub"));
        mockMvc.perform(get("/local/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Example repository"))
                .andExpect(jsonPath("$.stars").value(12))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/octocat/Hello-World.git"))
                .andExpect(jsonPath("$.createdAt").value("2011-01-26T19:01:12Z"));
        assertEquals(1, repositoryDetailsRepository.count());
        verify(client, times(4)).execute(any(), any());
    }

    @Test
    void getRepository_RepeatedServerFailures_EveryRequestStillCallsGitHub() throws Exception {
        //given
        when(client.execute(any(), any())).thenAnswer(invocation -> response(invocation.getArgument(0), 500));

        //when + then
        for (int i = 0; i < 6; i++) {
            mockMvc.perform(get("/repositories/octocat/Hello-World"))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.message").value("Unable to retrieve repository from GitHub"));
        }
        verify(client, times(6)).execute(any(), any());
    }

    private Response response(Request request, int status) throws Exception {
        String file = status == 200 ? "github/repository.json" : "github/error.json";
        String body = new ClassPathResource(file).getContentAsString(StandardCharsets.UTF_8);
        return Response.builder().request(request).status(status).reason("Test response")
                .headers(Map.of("Content-Type", List.of("application/json")))
                .body(body, StandardCharsets.UTF_8).build();
    }
}
