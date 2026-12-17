package com.govassist.backend.client;

import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSearchResponse;
import com.govassist.backend.exception.RagServiceBadGatewayException;
import com.govassist.backend.exception.RagServiceNotConfiguredException;
import com.govassist.backend.exception.RagServiceUnavailableException;
import com.govassist.backend.util.TextUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

/**
 * Server-to-server client for the RAG service. The API key is sent as
 * {@code X-API-Key} and never leaves this class; browsers never see it.
 *
 * <p>Every upstream failure is translated into one of three exceptions that
 * {@code GlobalExceptionHandler} maps to HTTP 503 / 502, so callers never deal
 * with raw HTTP client exceptions.
 */
@Component
public class RagClient {

    private static final Logger log = LoggerFactory.getLogger(RagClient.class);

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

    /** Calls {@code POST /v1/chat}. */
    public RagChatResponse chat(RagChatRequest request) {

        requireApiKey();

        RagChatResponse response = execute("chat", () -> restClient.post()
                .uri("/v1/chat")
                .header(API_KEY_HEADER, apiKey)
                .body(request)
                .retrieve()
                .body(RagChatResponse.class));

        if (response == null || response.getAnswer() == null) {
            throw new RagServiceBadGatewayException(
                    "RAG service returned an invalid response.",
                    null
            );
        }

        return response;
    }

    /** Calls {@code POST /v1/search}: matching source records, no generated answer. */
    public RagSearchResponse search(RagSearchRequest request) {

        requireApiKey();

        RagSearchResponse response = execute("search", () -> restClient.post()
                .uri("/v1/search")
                .header(API_KEY_HEADER, apiKey)
                .body(request)
                .retrieve()
                .body(RagSearchResponse.class));

        if (response == null) {
            throw new RagServiceBadGatewayException(
                    "RAG service returned an invalid response.",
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
     * Runs one upstream call and translates every failure mode:
     * network error/timeout -> 503, HTTP 503/429 -> 503, any other HTTP error or
     * unreadable body -> 502.
     */
    private <T> T execute(String operation, Supplier<T> call) {

        try {

            return call.get();

        } catch (ResourceAccessException ex) {

            log.warn("RAG {} call failed: service unreachable or timed out ({})",
                    operation, ex.getClass().getSimpleName());

            throw new RagServiceUnavailableException(
                    "RAG service is currently unreachable or timed out. Please try again later.",
                    ex
            );

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            log.warn("RAG {} call failed with HTTP {}", operation, status);
            // The upstream body can echo the user's input, so it is logged at DEBUG only.
            log.debug("RAG {} error body: {}", operation,
                    TextUtils.truncate(ex.getResponseBodyAsString(StandardCharsets.UTF_8), 500));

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

            log.warn("RAG {} call failed: could not process the response ({})",
                    operation, ex.getClass().getSimpleName());

            throw new RagServiceBadGatewayException(
                    "Unable to process the response from the RAG service.",
                    ex
            );
        }
    }
}
