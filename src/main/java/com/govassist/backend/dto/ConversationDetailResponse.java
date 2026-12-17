package com.govassist.backend.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Response of {@code GET /api/conversations/{id}}: the conversation and all its messages, oldest first. */
public record ConversationDetailResponse(
        UUID id,
        String title,
        Instant createdAt,
        Instant lastUpdated,
        List<MessageResponse> messages
) {
}
