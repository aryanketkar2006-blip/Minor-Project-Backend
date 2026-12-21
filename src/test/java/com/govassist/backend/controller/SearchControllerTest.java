package com.govassist.backend.controller;

import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSearchResponse;
import com.govassist.backend.dto.RagSource;
import com.govassist.backend.exception.RagServiceBadGatewayException;
import com.govassist.backend.exception.RagServiceUnavailableException;
import com.govassist.backend.support.AbstractApiTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SearchControllerTest extends AbstractApiTest {

    private static RagSearchResponse searchReply(RagSource... sources) {
        RagSearchResponse response = new RagSearchResponse();
        response.setSources(Arrays.asList(sources));
        return response;
    }

    private RagSearchRequest lastSentToRag() {
        ArgumentCaptor<RagSearchRequest> captor = ArgumentCaptor.forClass(RagSearchRequest.class);
        verify(ragClient).search(captor.capture());
        return captor.getValue();
    }

    @Test
    void searchReturnsTheSourcesAsABareJsonArray() throws Exception {
        when(ragClient.search(any())).thenReturn(searchReply(
                source(1, "Mukhyamantri Kisan Kalyan Yojana", "Madhya Pradesh"),
                source(2, "PM Kisan", "Madhya Pradesh")));

        postAs(UUID.randomUUID(), "/api/search", """
                {"query": "farmer income support", "state": "Madhya Pradesh", "scheme_name": null, "top_k": 5}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].scheme_name").value("Mukhyamantri Kisan Kalyan Yojana"))
                .andExpect(jsonPath("$[0].state").value("Madhya Pradesh"))
                .andExpect(jsonPath("$[0].title").value("Official guidelines 1"))
                .andExpect(jsonPath("$[0].url").value("https://example.gov.in/scheme/1"))
                .andExpect(jsonPath("$[0].page").value(1))
                .andExpect(jsonPath("$[0].verified_on").value("2026-12-01"))
                .andExpect(jsonPath("$[0].snippet").value("Snippet text 1"))
                .andExpect(jsonPath("$[1].scheme_name").value("PM Kisan"));

        RagSearchRequest sent = lastSentToRag();
        assertThat(sent.getQuery()).isEqualTo("farmer income support");
        assertThat(sent.getState()).isEqualTo("Madhya Pradesh");
        assertThat(sent.getSchemeName()).isNull();
        assertThat(sent.getTopK()).isEqualTo(5);
    }

    @Test
    void searchDefaultsTopKToFive_andForwardsSchemeName() throws Exception {
        when(ragClient.search(any())).thenReturn(searchReply());

        postAs(UUID.randomUUID(), "/api/search", """
                {"query": "housing for the poor", "scheme_name": "PM Awas"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        RagSearchRequest sent = lastSentToRag();
        assertThat(sent.getTopK()).isEqualTo(5);
        assertThat(sent.getState()).isNull();
        assertThat(sent.getSchemeName()).isEqualTo("PM Awas");
    }

    @Test
    void searchHonoursTheStateEvenIfRagIgnoredTheFilter() throws Exception {
        when(ragClient.search(any())).thenReturn(searchReply(
                source(1, "Gujarat scheme", "Gujarat"),
                source(2, "Maharashtra scheme", "Maharashtra"),
                source(3, "Scheme without a state", null)));

        postAs(UUID.randomUUID(), "/api/search", """
                {"query": "scholarship for students", "state": "Gujarat"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].scheme_name").value("Gujarat scheme"))
                .andExpect(jsonPath("$[1].scheme_name").value("Scheme without a state"));
    }

    @Test
    void searchWithNullSourcesReturnsAnEmptyArray() throws Exception {
        when(ragClient.search(any())).thenReturn(new RagSearchResponse());

        postAs(UUID.randomUUID(), "/api/search", "{\"query\": \"anything here\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void searchSupportsHindiQueries() throws Exception {
        String query = "\u0915\u093F\u0938\u093E\u0928\u094B\u0902 \u0915\u0947 \u0932\u093F\u090F \u092F\u094B\u091C\u0928\u093E"; // किसानों के लिए योजना
        when(ragClient.search(any())).thenReturn(searchReply());

        postAs(UUID.randomUUID(), "/api/search", "{\"query\": \"" + query + "\"}")
                .andExpect(status().isOk());

        assertThat(lastSentToRag().getQuery()).isEqualTo(query);
    }

    @ParameterizedTest(name = "state \"{0}\" is rejected")
    @ValueSource(strings = {"Punjab", "gujarat", "All", "Goa"})
    void invalidStateIsRejected(String state) throws Exception {
        postAs(UUID.randomUUID(), "/api/search", """
                {"query": "farmer support", "state": "%s"}
                """.formatted(state))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(containsString("state must be exactly one of")));

        verifyNoInteractions(ragClient);
    }

    @ParameterizedTest(name = "top_k {0} is rejected")
    @ValueSource(ints = {0, -1, 21, 1000})
    void topKOutOfRangeIsRejected(int topK) throws Exception {
        postAs(UUID.randomUUID(), "/api/search", """
                {"query": "farmer support", "top_k": %d}
                """.formatted(topK))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("top_k must be between 1 and 20")));

        verifyNoInteractions(ragClient);
    }

    @ParameterizedTest(name = "top_k {0} is accepted")
    @ValueSource(ints = {1, 5, 20})
    void topKInRangeIsForwarded(int topK) throws Exception {
        when(ragClient.search(any())).thenReturn(searchReply());

        postAs(UUID.randomUUID(), "/api/search", """
                {"query": "farmer support", "top_k": %d}
                """.formatted(topK))
                .andExpect(status().isOk());

        assertThat(lastSentToRag().getTopK()).isEqualTo(topK);
    }

    @Test
    void blankOrMissingQueryIsRejected() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/search", "{\"query\": \"   \"}").andExpect(status().isBadRequest());
        postAs(user, "/api/search", "{\"query\": \"a\"}").andExpect(status().isBadRequest());
        postAs(user, "/api/search", "{}").andExpect(status().isBadRequest());
        postAs(user, "/api/search", "{\"query\": \"" + "q".repeat(1001) + "\"}").andExpect(status().isBadRequest());

        verifyNoInteractions(ragClient);
    }

    @Test
    void ragUnavailable_returns503() throws Exception {
        when(ragClient.search(any())).thenThrow(new RagServiceUnavailableException("down", null));

        postAs(UUID.randomUUID(), "/api/search", "{\"query\": \"farmer support\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("RAG_SERVICE_UNAVAILABLE"));
    }

    @Test
    void ragError_returns502() throws Exception {
        when(ragClient.search(any())).thenThrow(new RagServiceBadGatewayException("broken", null));

        postAs(UUID.randomUUID(), "/api/search", "{\"query\": \"farmer support\"}")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("RAG_SERVICE_ERROR"));
    }

    @Test
    void searchDoesNotCreateAnythingInTheDatabase() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.search(any())).thenReturn(searchReply(source(1, "X", "Gujarat")));

        postAs(user, "/api/search", "{\"query\": \"farmer support\"}").andExpect(status().isOk());

        getAs(user, "/api/conversations").andExpect(jsonPath("$", hasSize(0)));
        getAs(user, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(0)));
    }
}
