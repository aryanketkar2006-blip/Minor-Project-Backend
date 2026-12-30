
package com.govassist.backend.service;

import com.govassist.backend.client.RagClient;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagFiltersResponse;
import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSearchResponse;
import com.govassist.backend.dto.RagSource;
import com.govassist.backend.dto.SupportedLanguages;
import com.govassist.backend.dto.SupportedStates;
import com.govassist.backend.util.TextUtils;

import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

/**
 * Validates requests and delegates to {@link RagClient}.
 *
 * Bean Validation on request DTOs is the first line of defence.
 * The checks here also protect callers that build requests in code.
 * Upstream failures are translated inside {@link RagClient}.
 */
@Service
public class RagService {

    private final RagClient ragClient;

    public RagService(RagClient ragClient) {
        this.ragClient = ragClient;
    }

    public RagChatResponse chat(RagChatRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Chat request cannot be empty."
            );
        }

        if (request.getQuestion() == null ||
                request.getQuestion().isBlank()) {
            throw new IllegalArgumentException(
                    "Question cannot be empty."
            );
        }

        if (request.getQuestion().length() < 2 ||
                request.getQuestion().length() > 1000) {
            throw new IllegalArgumentException(
                    "Question must contain between 2 and 1000 characters."
            );
        }

        requireValidState(request.getState());
        requireValidLanguage(request.getLanguage());

        // Build a fresh outbound request instead of mutating the caller's object.
        RagChatRequest outbound = new RagChatRequest(
                request.getQuestion(),
                request.getHistory() == null
                        ? List.of()
                        : request.getHistory(),
                TextUtils.blankToNull(request.getSchemeName()),
                request.getState(),
                request.getLanguage()
        );

        return ragClient.chat(outbound);
    }

    /**
     * Searches with the default top_k.
     */
    public List<RagSource> search(
            String query,
            String state,
            String schemeName
    ) {
        return search(
                query,
                state,
                schemeName,
                RagSearchRequest.DEFAULT_TOP_K
        );
    }

    /**
     * Scheme search without generating an answer.
     */
    public List<RagSource> search(
            String query,
            String state,
            String schemeName,
            Integer topK
    ) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "query cannot be empty."
            );
        }

        if (query.length() < 2 || query.length() > 1000) {
            throw new IllegalArgumentException(
                    "query must contain between 2 and 1000 characters."
            );
        }

        requireValidState(state);

        int effectiveTopK = topK == null
                ? RagSearchRequest.DEFAULT_TOP_K
                : topK;

        if (effectiveTopK < 1 ||
                effectiveTopK > RagSearchRequest.MAX_TOP_K) {
            throw new IllegalArgumentException(
                    "top_k must be between 1 and "
                            + RagSearchRequest.MAX_TOP_K + "."
            );
        }

        RagSearchRequest outbound = new RagSearchRequest(
                query.strip(),
                state,
                TextUtils.blankToNull(schemeName),
                effectiveTopK
        );

        RagSearchResponse response = ragClient.search(outbound);

        List<RagSource> sources = response.getSources() == null
                ? List.of()
                : response.getSources();

        // Safety net: honour the state filter even if RAG ignores it.
        return sources.stream()
                .filter(source -> source != null)
                .filter(source -> state == null
                        || source.getState() == null
                        || state.equals(source.getState()))
                .toList();
    }

    /**
     * Retrieves available filter options from the RAG service.
     *
     * @return states, categories, government types and employment types
     */
    public RagFiltersResponse getFilters() {
        return ragClient.getFilters();
    }

    public JsonNode getSchemes(Map<String, String> params) {
        return ragClient.getSchemes(params);
    }

    public JsonNode getScheme(String id) {
        return ragClient.getScheme(id);
    }

    public JsonNode recommend(Map<String, Object> profile) {
        return ragClient.recommend(profile);
    }

    private static void requireValidState(String state) {
        if (state != null && !SupportedStates.isSupported(state)) {
            throw new IllegalArgumentException(
                    SupportedStates.MESSAGE
            );
        }
    }

    private static void requireValidLanguage(String language) {
        if (language != null &&
                !SupportedLanguages.isSupported(language)) {
            throw new IllegalArgumentException(
                    SupportedLanguages.MESSAGE
            );
        }
    }
}
