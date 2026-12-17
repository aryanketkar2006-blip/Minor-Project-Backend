package com.govassist.backend.repository;

import com.govassist.backend.entity.Conversation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository
        extends JpaRepository<Conversation, UUID> {

    List<Conversation> findByUser_IdOrderByUpdatedAtDesc(UUID userId);

    List<Conversation> findByUser_IdOrderByUpdatedAtDesc(UUID userId, Pageable pageable);

    /**
     * Ownership-enforcing lookup: returns the conversation only if it belongs to
     * {@code userId}. Use this instead of {@code findById} for anything reachable
     * from an API request, so another user's row is never loaded (IDOR protection).
     */
    Optional<Conversation> findByIdAndUser_Id(UUID id, UUID userId);
}
