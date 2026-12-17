package com.govassist.backend.support;

import com.govassist.backend.client.RagClient;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagSource;
import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Base class for tests that exercise the real HTTP layer: the real Spring
 * Security filter chain, validation, controllers, services, JPA and an in-memory
 * H2 database. Only the outbound RAG HTTP client is mocked, so tests never need
 * a network connection or a RAG API key.
 *
 * <p>Authentication is simulated with Spring Security's {@code jwt()} request
 * post-processor, which stands in for a verified Supabase token. Each test
 * creates its own random users, so tests never interfere with each other.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractApiTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    protected RagClient ragClient;

    protected MockMvc mvc;

    @BeforeEach
    public void setUpMockMvc() {
        mvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    // ------------------------------------------------------------------ auth

    /** Simulates a verified token for {@code userId} carrying a unique e-mail claim. */
    protected static RequestPostProcessor asUser(UUID userId) {
        return asUser(userId, "user-" + userId + "@example.com");
    }

    /** Simulates a verified token; pass {@code email = null} for a token without an e-mail claim. */
    protected static RequestPostProcessor asUser(UUID userId, String email) {
        return jwt().jwt(token -> {
            token.subject(userId.toString());
            if (email != null) {
                token.claim("email", email);
            }
        });
    }

    // -------------------------------------------------------------- requests

    protected ResultActions getAs(UUID user, String path) throws Exception {
        return mvc.perform(get(path).with(asUser(user)));
    }

    protected ResultActions deleteAs(UUID user, String path) throws Exception {
        return mvc.perform(delete(path).with(asUser(user)));
    }

    protected ResultActions postAs(UUID user, String path, String jsonBody) throws Exception {
        return mvc.perform(post(path)
                .with(asUser(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody.getBytes(StandardCharsets.UTF_8)));
    }

    protected ResultActions putAs(UUID user, String path, String jsonBody) throws Exception {
        return mvc.perform(put(path)
                .with(asUser(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody.getBytes(StandardCharsets.UTF_8)));
    }

    // ------------------------------------------------------------- responses

    /** Reads a JSON path from a response body, decoding it as UTF-8. */
    protected static <T> T read(MvcResult result, String jsonPath) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, jsonPath);
    }

    protected static UUID readId(MvcResult result, String jsonPath) throws Exception {
        String id = read(result, jsonPath);
        return UUID.fromString(id);
    }

    // ------------------------------------------------------------ RAG fixtures

    protected static RagSource source(int id, String schemeName, String state) {
        RagSource source = new RagSource();
        source.setId(id);
        source.setSchemeName(schemeName);
        source.setState(state);
        source.setTitle("Official guidelines " + id);
        source.setUrl("https://example.gov.in/scheme/" + id);
        source.setPage(id);
        source.setVerifiedOn("2026-12-01");
        source.setSnippet("Snippet text " + id);
        return source;
    }

    protected static RagChatResponse ragReply(String answer, boolean grounded, RagSource... sources) {
        RagChatResponse response = new RagChatResponse();
        response.setAnswer(answer);
        response.setGrounded(grounded);
        response.setSources(List.of(sources));
        return response;
    }
}
