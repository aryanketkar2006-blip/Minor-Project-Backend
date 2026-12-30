package com.govassist.backend.security;

import com.govassist.backend.support.AbstractApiTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Authentication, CORS and session behaviour of the security filter chain. */
class SecurityIntegrationTest extends AbstractApiTest {

    private static final String ANY_ID = "11111111-2222-3333-4444-555555555555";

    @Test
    void testEndpointIsPublic() throws Exception {
        mvc.perform(get("/api/test"))
                .andExpect(status().isOk())
                .andExpect(content().string("Government Services Assistant Backend is running!"));
    }

    static Stream<Arguments> protectedEndpoints() {
        return Stream.of(
                Arguments.of("GET", "/api/filters"),
                Arguments.of("GET", "/api/schemes"),
                Arguments.of("GET", "/api/schemes/1"),
                Arguments.of("POST", "/api/recommend"),
                Arguments.of("GET", "/api/profile"),
                Arguments.of("PUT", "/api/profile"),
                Arguments.of("POST", "/api/chat"),
                Arguments.of("POST", "/api/search"),
                Arguments.of("GET", "/api/conversations"),
                Arguments.of("POST", "/api/conversations"),
                Arguments.of("GET", "/api/conversations/" + ANY_ID),
                Arguments.of("DELETE", "/api/conversations/" + ANY_ID),
                Arguments.of("GET", "/api/conversations/" + ANY_ID + "/messages"),
                Arguments.of("GET", "/api/saved-schemes"),
                Arguments.of("POST", "/api/saved-schemes"),
                Arguments.of("DELETE", "/api/saved-schemes/" + ANY_ID)
        );
    }

    @ParameterizedTest(name = "{0} {1} without a token -> 401")
    @MethodSource("protectedEndpoints")
    void protectedEndpointsRejectRequestsWithoutToken(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ragClient);
    }

    @ParameterizedTest(name = "{0} {1} with a malformed token -> 401")
    @MethodSource("protectedEndpoints")
    void protectedEndpointsRejectMalformedToken(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)
                        .header("Authorization", "Bearer not-a-real-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ragClient);
    }

    @Test
    void corsPreflightFromFrontendOriginIsAllowed() throws Exception {
        mvc.perform(options("/api/chat")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    }

    @Test
    void corsPreflightFromUnknownOriginIsRejected() throws Exception {
        mvc.perform(options("/api/chat")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedRequestsDoNotCreateAnHttpSession() throws Exception {
        UUID user = UUID.randomUUID();

        MvcResult result = getAs(user, "/api/profile")
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void tokenWithNonUuidSubjectIsRejected() throws Exception {
        mvc.perform(get("/api/profile")
                        .with(jwt().jwt(token -> token.subject("not-a-uuid"))))
                .andExpect(status().isUnauthorized());
    }
}
