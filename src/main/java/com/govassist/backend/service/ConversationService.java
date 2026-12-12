
package com.govassist.backend.service;

import com.govassist.backend.entity.Conversation;
import com.govassist.backend.repository.ConversationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;

    public ConversationService(ConversationRepository conversationRepository) {
        this.conversationRepository = conversationRepository;
    }

    public Conversation create(Conversation conversation) {
        return conversationRepository.save(conversation);
    }

    public List<Conversation> getUserConversations(UUID userId) {
        return conversationRepository.findByUser_IdOrderByUpdatedAtDesc(userId);
    }

    public void delete(UUID conversationId) {
        conversationRepository.deleteById(conversationId);
    }
}
