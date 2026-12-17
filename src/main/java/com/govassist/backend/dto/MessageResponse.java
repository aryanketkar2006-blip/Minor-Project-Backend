package com.govassist.backend.dto;

import com.govassist.backend.entity.ChatMessage;
import com.govassist.backend.entity.ChatMessageSource;
import com.govassist.backend.util.TimeUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A stored chat message. Assistant messages carry the {@code grounded} flag and
 * the cited {@code sources} (same shape as in the live {@code /api/chat}
 * response) so old answers keep their citations when a conversation is reopened.
 * User messages have {@code grounded = null} and no sources.
 */
public record MessageResponse(
        UUID id,
        String role,
        String content,
        Instant createdAt,
        Boolean grounded,
        List<RagSource> sources
) {

    /** Must be called inside a transaction: reads the lazy {@code sources} collection. */
    public static MessageResponse from(ChatMessage message) {
        List<RagSource> sources = message.getSources().stream()
                .map(MessageResponse::toRagSource)
                .toList();

        return new MessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                TimeUtils.toInstant(message.getCreatedAt()),
                message.getGrounded(),
                sources
        );
    }

    private static RagSource toRagSource(ChatMessageSource stored) {
        RagSource source = new RagSource();
        source.setId(stored.getSourceId());
        source.setSchemeName(stored.getSchemeName());
        source.setState(stored.getState());
        source.setTitle(stored.getTitle());
        source.setUrl(stored.getUrl());
        source.setPage(stored.getPage());
        source.setVerifiedOn(stored.getVerifiedOn());
        source.setSnippet(stored.getSnippet());
        return source;
    }
}
