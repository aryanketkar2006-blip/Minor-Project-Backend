
package com.govassist.backend.client;

import com.govassist.backend.dto.RagChatHistoryMessage;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSearchResponse;
import com.govassist.backend.exception.RagServiceBadGatewayException;
import com.govassist.backend.exception.RagServiceNotConfiguredException;
import com.govassist.backend.exception.RagServiceUnavailableException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Verifies the exact HTTP contract with the RAG service without any network:
 * request bodies and headers, response parsing, and error translation.
 */
class RagClientTest {

    private static final String BASE = "https://rag.example.test";
    private static final String KEY = "test-key-not-a-secret";

    private static final String CHAT_RESPONSE = """
            {"answer": "Ladli Behna pays Rs 1250 [1].",
             "grounded": true,
             "a_field_added_by_rag_later": 42,
             "sources": [{"id": 1, "scheme_name": "Ladli Behna Yojana", "state": "Madhya Pradesh",
                          "title": "Guidelines", "url": "https://example.gov.in/ladli.pdf", "page": 3,
                          "verified_on": "2026-12-01", "snippet": "Monthly aid.", "another_new_field": "x"}]}
            """;

    private MockRestServiceServer server;
    private RagClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new RagClient(builder, BASE, KEY);
    }

    private static RagChatRequest chatRequest() {
        return new RagChatRequest("What is Ladli Behna Yojana?", List.of(), null, null, null);
    }

    // ------------------------------------------------------------------ chat

    @Test
    void chatSendsTheDocumentedRequest_andParsesTheResponse() throws Exception {
        RagChatRequest request = new RagChatRequest(
                "What is Ladli Behna Yojana?",
                List.of(new RagChatHistoryMessage("user", "hi")),
                "Ladli Behna Yojana",
                "Madhya Pradesh",
                "en");

        // Inbound-only field: must never reach the RAG service.
        request.setConversationId(UUID.randomUUID());

        server.expect(requestTo(BASE + "/v1/chat"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-API-Key", KEY))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.question").value("What is Ladli Behna Yojana?"))
                .andExpect(jsonPath("$.state").value("Madhya Pradesh"))
                .andExpect(jsonPath("$.language").value("en"))
                .andExpect(jsonPath("$.scheme_name").value("Ladli Behna Yojana"))
                .andExpect(jsonPath("$.history", hasSize(1)))
                .andExpect(jsonPath("$.history[0].role").value("user"))
                .andExpect(jsonPath("$.conversationId").doesNotExist())
                .andRespond(withSuccess(CHAT_RESPONSE, MediaType.APPLICATION_JSON));

        RagChatResponse response = client.chat(request);

        assertThat(response.getAnswer()).isEqualTo("Ladli Behna pays Rs 1250 [1].");
        assertThat(response.isGrounded()).isTrue();
        assertThat(response.getSources()).hasSize(1);
        assertThat(response.getSources().get(0).getId()).isEqualTo(1);
        assertThat(response.getSources().get(0).getSchemeName()).isEqualTo("Ladli Behna Yojana");
        assertThat(response.getSources().get(0).getState()).isEqualTo("Madhya Pradesh");
        assertThat(response.getSources().get(0).getPage()).isEqualTo(3);
        assertThat(response.getSources().get(0).getVerifiedOn()).isEqualTo("2026-12-01");

        server.verify();
    }

    @Test
    void chatOmitsFieldsThatAreNull() {
        server.expect(requestTo(BASE + "/v1/chat"))
                .andExpect(jsonPath("$.question").value("What is Ladli Behna Yojana?"))
                .andExpect(jsonPath("$.history").isArray())
                .andExpect(jsonPath("$.state").doesNotExist())
                .andExpect(jsonPath("$.language").doesNotExist())
                .andExpect(jsonPath("$.scheme_name").doesNotExist())
                .andRespond(withSuccess(CHAT_RESPONSE, MediaType.APPLICATION_JSON));

        client.chat(chatRequest());

        server.verify();
    }

    @Test
    void chatBodyKeepsHindiTextIntact() {
        String hindi = "\u0932\u093E\u0921\u0932\u0940 \u092C\u0939\u0928\u093E \u092F\u094B\u091C\u0928\u093E \u0915\u094D\u092F\u093E \u0939\u0948?";

        server.expect(requestTo(BASE + "/v1/chat"))
                .andExpect(jsonPath("$.question").value(hindi))
                .andExpect(jsonPath("$.language").value("hi"))
                .andRespond(withSuccess(CHAT_RESPONSE, MediaType.APPLICATION_JSON));

        client.chat(new RagChatRequest(hindi, List.of(), null, null, "hi"));

        server.verify();
    }

    @Test
    void chatReadsHindiAnswersIntact() {
        String answer = "\u0932\u093E\u0921\u0932\u0940 \u092C\u0939\u0928\u093E \u092F\u094B\u091C\u0928\u093E [1]\u0964";
        String body = "{\"answer\": \"" + answer + "\", \"grounded\": true, \"sources\": []}";

        server.expect(requestTo(BASE + "/v1/chat"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        assertThat(client.chat(chatRequest()).getAnswer()).isEqualTo(answer);
    }

    // ---------------------------------------------------------------- search

    @Test
    void searchSendsTheDocumentedRequest_andParsesTheSources() {
        server.expect(requestTo(BASE + "/v1/search"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-API-Key", KEY))
                .andExpect(jsonPath("$.query").value("farmer support"))
                .andExpect(jsonPath("$.state").value("Gujarat"))
                .andExpect(jsonPath("$.top_k").value(3))
                .andExpect(jsonPath("$.scheme_name").doesNotExist())
                .andRespond(withSuccess("""
                        [
                          {
                            "id": 1,
                            "scheme_name": "Kisan Suryodaya",
                            "state": "Gujarat",
                            "title": "T",
                            "url": "https://example.gov.in/k",
                            "page": 1,
                            "verified_on": "2026-12-01",
                            "snippet": "s",
                            "another_new_field": "x"
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));

        RagSearchResponse response = client.search(
                new RagSearchRequest("farmer support", "Gujarat", null, 3));

        assertThat(response.getSources()).hasSize(1);
        assertThat(response.getSources().get(0).getSchemeName()).isEqualTo("Kisan Suryodaya");
        assertThat(response.getSources().get(0).getState()).isEqualTo("Gujarat");

        server.verify();
    }

    @Test
    void searchForwardsSchemeNameWhenGiven() {
        server.expect(requestTo(BASE + "/v1/search"))
                .andExpect(jsonPath("$.scheme_name").value("PM Awas"))
                .andExpect(jsonPath("$.state").doesNotExist())
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(client.search(
                new RagSearchRequest("housing", null, "PM Awas", 5)).getSources()).isEmpty();

        server.verify();
    }

    @Test
    void searchWithEmptyBodyIsABadGateway() {
        server.expect(requestTo(BASE + "/v1/search"))
                .andRespond(withSuccess());

        assertThatThrownBy(() ->
                client.search(new RagSearchRequest("housing", null, null, 5)))
                .isInstanceOf(RagServiceBadGatewayException.class);
    }

    // ------------------------------------------------------------ error mapping

    static Stream<Arguments> httpErrors() {
        return Stream.of(
                Arguments.of(503, RagServiceUnavailableException.class),
                Arguments.of(429, RagServiceUnavailableException.class),
                Arguments.of(500, RagServiceBadGatewayException.class),
                Arguments.of(502, RagServiceBadGatewayException.class),
                Arguments.of(504, RagServiceBadGatewayException.class),
                Arguments.of(401, RagServiceBadGatewayException.class),
                Arguments.of(403, RagServiceBadGatewayException.class),
                Arguments.of(404, RagServiceBadGatewayException.class),
                Arguments.of(422, RagServiceBadGatewayException.class)
        );
    }

    @ParameterizedTest(name = "chat: upstream HTTP {0} -> {1}")
    @MethodSource("httpErrors")
    void chatTranslatesUpstreamHttpErrors(
            int status,
            Class<? extends RuntimeException> expected) {

        server.expect(requestTo(BASE + "/v1/chat"))
                .andRespond(withStatus(HttpStatusCode.valueOf(status))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\": \"upstream said no\"}"));

        assertThatThrownBy(() -> client.chat(chatRequest()))
                .isInstanceOf(expected);
    }

    @ParameterizedTest(name = "search: upstream HTTP {0} -> {1}")
    @MethodSource("httpErrors")
    void searchTranslatesUpstreamHttpErrors(
            int status,
            Class<? extends RuntimeException> expected) {

        server.expect(requestTo(BASE + "/v1/search"))
                .andRespond(withStatus(HttpStatusCode.valueOf(status))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\": \"upstream said no\"}"));

        assertThatThrownBy(() ->
                client.search(new RagSearchRequest("housing", null, null, 5)))
                .isInstanceOf(expected);
    }

    @Test
    void networkFailuresAreReportedAsUnavailable() {
        server.expect(requestTo(BASE + "/v1/chat"))
                .andRespond(withException(new IOException("connection reset")));

        assertThatThrownBy(() -> client.chat(chatRequest()))
                .isInstanceOf(RagServiceUnavailableException.class);
    }

    @Test
    void unreadableOrIncompleteResponsesAreBadGateways() {
        server.expect(requestTo(BASE + "/v1/chat"))
                .andRespond(withSuccess("this is not json", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.chat(chatRequest()))
                .isInstanceOf(RagServiceBadGatewayException.class);

        server.reset();

        server.expect(requestTo(BASE + "/v1/chat"))
                .andRespond(withSuccess("{\"grounded\": true}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.chat(chatRequest()))
                .isInstanceOf(RagServiceBadGatewayException.class);

        server.reset();

        server.expect(requestTo(BASE + "/v1/chat"))
                .andRespond(withSuccess());

        assertThatThrownBy(() -> client.chat(chatRequest()))
                .isInstanceOf(RagServiceBadGatewayException.class);
    }

    @Test
    void errorMessagesNeverContainTheApiKey() {
        server.expect(requestTo(BASE + "/v1/chat"))
                .andRespond(withStatus(HttpStatusCode.valueOf(401)));

        assertThatThrownBy(() -> client.chat(chatRequest()))
                .isInstanceOf(RagServiceBadGatewayException.class)
                .hasMessageNotContaining(KEY);
    }

    // ------------------------------------------- filters, schemes, recommend

    @Test
    void filtersAreRequestedWithTheApiKey() {
        server.expect(requestTo(BASE + "/v1/filters"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-API-Key", KEY))
                .andRespond(withSuccess("{\"categories\": [\"Health\"]}", MediaType.APPLICATION_JSON));

        assertThat(client.getFilters().getCategories()).containsExactly("Health");

        server.verify();
    }

    @Test
    void schemesForwardsAllSevenFiltersEncoded() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("state", "Madhya Pradesh");
        params.put("q", "a&b=c+d");
        params.put("govt_type", "State");
        params.put("category", "Women & Child");
        params.put("employment", "Self-employed");
        params.put("gender", "Female");
        params.put("max_income", "150000");
        params.put("unsupported", "x");

        server.expect(requestTo(URI.create(BASE + "/v1/schemes?state=Madhya%20Pradesh&q=a%26b%3Dc%2Bd"
                        + "&govt_type=State&category=Women%20%26%20Child&employment=Self-employed"
                        + "&gender=Female&max_income=150000")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-API-Key", KEY))
                .andRespond(withSuccess("{\"total\": 0, \"schemes\": [], \"new_field\": 1}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.getSchemes(params).toString()).contains("\"total\":0", "\"new_field\":1");

        server.verify();
    }

    @Test
    void schemesOmitsBlankFilters() {
        server.expect(requestTo(URI.create(BASE + "/v1/schemes")))
                .andRespond(withSuccess("{\"total\": 0, \"schemes\": []}", MediaType.APPLICATION_JSON));

        client.getSchemes(Map.of("state", "", "q", "   "));

        server.verify();
    }

    @Test
    void schemeDetailKeepsTheIdAndAllFields() {
        server.expect(requestTo(BASE + "/v1/schemes/100"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-API-Key", KEY))
                .andRespond(withSuccess(
                        "{\"id\": 100, \"sections\": {\"later\": [\"x\"]}, \"full_text\": null}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.getScheme("100").toString())
                .contains("\"sections\":{\"later\":[\"x\"]}", "\"full_text\":null");

        server.verify();
    }

    @Test
    void recommendForwardsTheProfileWithItsJsonTypes() {
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("state", "Madhya Pradesh");
        profile.put("gender", "Female");
        profile.put("age", 28);
        profile.put("annual_income", 150000);
        profile.put("category", "OBC");
        profile.put("marital_status", "Married");
        profile.put("disability", false);
        profile.put("occupation", "Farmer");
        profile.put("widow", false);

        server.expect(requestTo(BASE + "/v1/recommend"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-API-Key", KEY))
                .andExpect(jsonPath("$.state").value("Madhya Pradesh"))
                .andExpect(jsonPath("$.gender").value("Female"))
                .andExpect(jsonPath("$.age").value(28))
                .andExpect(jsonPath("$.annual_income").value(150000))
                .andExpect(jsonPath("$.category").value("OBC"))
                .andExpect(jsonPath("$.marital_status").value("Married"))
                .andExpect(jsonPath("$.disability").value(false))
                .andExpect(jsonPath("$.occupation").value("Farmer"))
                .andExpect(jsonPath("$.widow").value(false))
                .andRespond(withSuccess("{\"matches\": [{\"match\": \"check\", \"why\": \"y\"}]}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.recommend(profile).toString())
                .contains("\"match\":\"check\"", "\"why\":\"y\"");

        server.verify();
    }

    @ParameterizedTest(name = "scheme detail: upstream HTTP {0} -> {1}")
    @MethodSource("httpErrors")
    void schemeDetailTranslatesUpstreamHttpErrors(
            int status,
            Class<? extends RuntimeException> expected) {

        server.expect(requestTo(BASE + "/v1/schemes/1"))
                .andRespond(withStatus(HttpStatusCode.valueOf(status)));

        assertThatThrownBy(() -> client.getScheme("1"))
                .isInstanceOf(expected);
    }

    // ------------------------------------------------------------ configuration

    @ParameterizedTest(name = "api key \"{0}\" -> not configured, no HTTP call")
    @ValueSource(strings = {"", "   "})
    void missingApiKeyFailsFastWithoutCallingRag(String blankKey) {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer strict = MockRestServiceServer.bindTo(builder).build();
        RagClient unconfigured = new RagClient(builder, BASE, blankKey);

        assertThatThrownBy(() -> unconfigured.chat(chatRequest()))
                .isInstanceOf(RagServiceNotConfiguredException.class);

        assertThatThrownBy(() ->
                unconfigured.search(new RagSearchRequest("housing", null, null, 5)))
                .isInstanceOf(RagServiceNotConfiguredException.class);

        assertThatThrownBy(() -> unconfigured.getSchemes(Map.of()))
                .isInstanceOf(RagServiceNotConfiguredException.class);

        assertThatThrownBy(() -> unconfigured.getScheme("1"))
                .isInstanceOf(RagServiceNotConfiguredException.class);

        assertThatThrownBy(() -> unconfigured.recommend(Map.of()))
                .isInstanceOf(RagServiceNotConfiguredException.class);

        strict.verify(); // no request was expected, so none may have been made
    }
}
