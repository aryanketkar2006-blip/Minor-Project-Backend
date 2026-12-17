package com.govassist.backend.repository;

import com.govassist.backend.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findByConversation_IdOrderByCreatedAtAsc(UUID conversationId);

    /** Newest first; pass a {@code PageRequest} to fetch only the last N messages. */
    List<ChatMessage> findByConversation_IdOrderByCreatedAtDesc(UUID conversationId, Pageable pageable);

    /**
     * Deletes entity by entity (not a bulk statement) so Hibernate also removes
     * each message's {@code chat_message_sources} rows. Must run in a transaction.
     */
    void deleteByConversation_Id(UUID conversationId);
}
