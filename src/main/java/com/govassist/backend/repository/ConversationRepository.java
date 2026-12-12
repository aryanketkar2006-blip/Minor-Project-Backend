
package com.govassist.backend.repository;

import com.govassist.backend.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConversationRepository
        extends JpaRepository<Conversation, UUID> {

    List<Conversation> findByUser_IdOrderByUpdatedAtDesc(UUID userId);
}
