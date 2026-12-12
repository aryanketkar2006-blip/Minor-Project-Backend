
package com.govassist.backend.service;

import com.govassist.backend.client.RagClient;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;

import org.springframework.stereotype.Service;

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

        return ragClient.chat(request);
    }
}
