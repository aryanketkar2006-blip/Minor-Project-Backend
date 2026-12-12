
package com.govassist.backend.client;

import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.exception.RagServiceBadGatewayException;
import com.govassist.backend.exception.RagServiceNotConfiguredException;
import com.govassist.backend.exception.RagServiceUnavailableException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class RagClient {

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

    public RagChatResponse chat(RagChatRequest request) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new RagServiceNotConfiguredException(
                    "RAG service is not configured. Contact the administrator."
            );
        }

        try {

            RagChatResponse response = restClient.post()
                    .uri("/v1/chat")
                    .header("X-API-Key", apiKey)
                    .body(request)
                    .retrieve()
                    .body(RagChatResponse.class);

            if (response == null || response.getAnswer() == null) {
                throw new RagServiceBadGatewayException(
                        "RAG service returned an invalid response.",
                        null
                );
            }

            return response;

        } catch (ResourceAccessException ex) {

            throw new RagServiceUnavailableException(
                    "RAG service is currently unreachable or timed out. Please try again later.",
                    ex
            );

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 503 ||
                    ex.getStatusCode().value() == 429) {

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

            throw new RagServiceBadGatewayException(
                    "Unable to process the response from the RAG service.",
                    ex
            );
        }
    }
}
