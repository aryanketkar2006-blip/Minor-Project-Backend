package com.govassist.backend.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of {@code GET /api/conversations}.
 *
 * @param lastMessage a single-line preview (at most 200 characters) of the most
 *                    recent message; {@code null} for a conversation with no messages yet
 */
public record ConversationSummaryResponse(
        UUID id,
        String title,
        String lastMessage,
        Instant lastUpdated
) {
}
