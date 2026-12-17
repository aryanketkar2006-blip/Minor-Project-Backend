package com.govassist.backend.dto;

import java.util.List;
import java.util.UUID;

/**
 * Response of {@code POST /api/chat}: the RAG answer exactly as before
 * ({@code answer}, {@code sources}, {@code grounded}) plus the id of the
 * conversation the exchange was stored in, so the frontend can continue it.
 *
 * <p>{@code grounded = false} with empty {@code sources} means RAG found no
 * verified answer; the frontend must present that as "no verified information",
 * never as official guidance.
 */
public record ChatResponse(
        String answer,
        List<RagSource> sources,
        boolean grounded,
        UUID conversationId
) {

    public static ChatResponse from(RagChatResponse rag, UUID conversationId) {
        List<RagSource> sources = rag.getSources() == null ? List.of() : rag.getSources();
        return new ChatResponse(rag.getAnswer(), sources, rag.isGrounded(), conversationId);
    }
}
