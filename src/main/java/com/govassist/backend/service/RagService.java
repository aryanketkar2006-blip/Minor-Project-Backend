package com.govassist.backend.service;

import com.govassist.backend.client.RagClient;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSearchResponse;
import com.govassist.backend.dto.RagSource;
import com.govassist.backend.dto.SupportedLanguages;
import com.govassist.backend.dto.SupportedStates;
import com.govassist.backend.util.TextUtils;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Validates requests and delegates to {@link RagClient}.
 *
 * <p>Bean Validation on the request DTOs is the first line of defence; the
 * checks here protect callers that build requests in code. Upstream failures are
 * translated to {@code RagService*Exception}s inside {@link RagClient}.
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
        // history is always sent as a list (empty when absent) and a blank
        // scheme_name is dropped, so RAG never receives an empty-string filter.
        RagChatRequest outbound = new RagChatRequest(
                request.getQuestion(),
                request.getHistory() == null ? List.of() : request.getHistory(),
                TextUtils.blankToNull(request.getSchemeName()),
                request.getState(),
                request.getLanguage()
        );

        return ragClient.chat(outbound);
    }

    /** Searches with the default {@code top_k}. */
    public List<RagSource> search(String query, String state, String schemeName) {
        return search(query, state, schemeName, RagSearchRequest.DEFAULT_TOP_K);
    }

    /**
     * Scheme search (no generated answer).
     *
     * @param state  optional; one of the six supported states, or null for all states
     * @param topK   optional; 1..{@value RagSearchRequest#MAX_TOP_K}, default
     *               {@value RagSearchRequest#DEFAULT_TOP_K}
     * @return matching sources, possibly empty; never null
     */
    public List<RagSource> search(String query, String state, String schemeName, Integer topK) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query cannot be empty.");
        }

        if (query.length() < 2 || query.length() > 1000) {
            throw new IllegalArgumentException(
                    "query must contain between 2 and 1000 characters."
            );
        }

        requireValidState(state);

        int effectiveTopK = topK == null ? RagSearchRequest.DEFAULT_TOP_K : topK;

        if (effectiveTopK < 1 || effectiveTopK > RagSearchRequest.MAX_TOP_K) {
            throw new IllegalArgumentException(
                    "top_k must be between 1 and " + RagSearchRequest.MAX_TOP_K + "."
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
                ? List.<RagSource>of()
                : response.getSources();

        // Safety net: if the RAG service ignored the state filter, still honour it.
        // Sources that carry no state of their own are kept (we cannot tell), and
        // stray null entries are dropped.
        return sources.stream()
                .filter(source -> source != null)
                .filter(source -> state == null
                        || source.getState() == null
                        || state.equals(source.getState()))
                .toList();
    }

    private static void requireValidState(String state) {
        if (state != null && !SupportedStates.isSupported(state)) {
            throw new IllegalArgumentException(SupportedStates.MESSAGE);
        }
    }

    private static void requireValidLanguage(String language) {
        if (language != null && !SupportedLanguages.isSupported(language)) {
            throw new IllegalArgumentException(SupportedLanguages.MESSAGE);
        }
    }
}
