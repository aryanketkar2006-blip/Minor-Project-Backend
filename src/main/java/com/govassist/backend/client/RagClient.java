
package com.govassist.backend.client;

import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagFiltersResponse;
import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSearchResponse;
import com.govassist.backend.dto.RagSource;
import com.govassist.backend.exception.RagServiceBadGatewayException;
import com.govassist.backend.exception.RagServiceNotConfiguredException;
import com.govassist.backend.exception.RagServiceUnavailableException;
import com.govassist.backend.util.TextUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server-to-server client for the RAG service.
 * The API key is sent as X-API-Key and never leaves this class.
 */
@Component
public class RagClient {

    private static final Logger log =
            LoggerFactory.getLogger(RagClient.class);

    private static final String API_KEY_HEADER = "X-API-Key";

    private final RestClient restClient;
    private final String apiKey;

    public RagClient(
            RestClient.Builder builder,
            @Value("${rag.api.base-url}") String baseUrl,
            @Value("${rag.api.key}") String apiKey
    ) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .build();

        this.apiKey = apiKey;
    }

    /**
     * Calls POST /v1/chat.
     */
    public RagChatResponse chat(RagChatRequest request) {

        requireApiKey();

        RagChatResponse response = execute("chat", () ->
                restClient.post()
                        .uri("/v1/chat")
                        .header(API_KEY_HEADER, apiKey)
                        .body(request)
                        .retrieve()
                        .body(RagChatResponse.class)
        );

        if (response == null || response.getAnswer() == null) {
            throw new RagServiceBadGatewayException(
                    "RAG service returned an invalid response.",
                    null
            );
        }

        return response;
    }

    /**
     * Calls POST /v1/search.
     * RAG returns a bare JSON array of source records,
     * which is wrapped in RagSearchResponse for the backend.
     */
    public RagSearchResponse search(RagSearchRequest request) {

        requireApiKey();

        List<RagSource> sources = execute("search", () ->
                restClient.post()
                        .uri("/v1/search")
                        .header(API_KEY_HEADER, apiKey)
                        .body(request)
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<RagSource>>() {})
        );

        if (sources == null) {
            throw new RagServiceBadGatewayException(
                    "RAG service returned an invalid response.",
                    null
            );
        }

        RagSearchResponse response = new RagSearchResponse();
        response.setSources(sources);

        return response;
    }

    /**
     * Calls GET /v1/filters to retrieve dropdown filter options.
     */
    public RagFiltersResponse getFilters() {

        requireApiKey();

        RagFiltersResponse response = execute("filters", () ->
                restClient.get()
                        .uri("/v1/filters")
                        .header(API_KEY_HEADER, apiKey)
                        .retrieve()
                        .body(RagFiltersResponse.class)
        );

        if (response == null) {
            throw new RagServiceBadGatewayException(
                    "RAG service returned an invalid filters response.",
                    null
            );
        }

        return response;
    }

    private void requireApiKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new RagServiceNotConfiguredException(
                    "RAG service is not configured. Contact the administrator."
            );
        }
    }

    /**
     * Executes an upstream call and translates failures:
     * network errors -> 503
     * HTTP 503/429 -> 503
     * other HTTP errors or unreadable responses -> 502
     */
    private <T> T execute(String operation, Supplier<T> call) {

        try {

            return call.get();

        } catch (ResourceAccessException ex) {

            log.warn(
                    "RAG {} call failed: service unreachable or timed out ({})",
                    operation,
                    ex.getClass().getSimpleName()
            );

            throw new RagServiceUnavailableException(
                    "RAG service is currently unreachable or timed out. Please try again later.",
                    ex
            );

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            log.warn("RAG {} call failed with HTTP {}", operation, status);

            log.debug(
                    "RAG {} error body: {}",
                    operation,
                    TextUtils.truncate(
                            ex.getResponseBodyAsString(StandardCharsets.UTF_8),
                            500
                    )
            );

            if (status == 503 || status == 429) {

                throw new RagServiceUnavailableException(
                        "RAG service is temporarily unavailable. Please try again later.",
                        ex
                );
            }

            throw new RagServiceBadGatewayException(
                    "RAG service returned an error. Please try again later.",
                    ex
            );

        } catch (RestClientException ex) {

            log.warn(
                    "RAG {} call failed: could not process the response ({})",
                    operation,
                    ex.getClass().getSimpleName()
            );

            throw new RagServiceBadGatewayException(
                    "Unable to process the response from the RAG service.",
                    ex
            );
        }
    }
}
