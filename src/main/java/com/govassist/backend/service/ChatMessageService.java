
package com.govassist.backend.service;

import com.govassist.backend.entity.ChatMessage;
import com.govassist.backend.repository.ChatMessageRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ChatMessageService {

    private final ChatMessageRepository chatMessageRepository;

    public ChatMessageService(ChatMessageRepository chatMessageRepository) {
        this.chatMessageRepository = chatMessageRepository;
    }

    public ChatMessage save(ChatMessage message) {
        return chatMessageRepository.save(message);
    }

    public List<ChatMessage> getConversationMessages(UUID conversationId) {
        return chatMessageRepository
                .findByConversation_IdOrderByCreatedAtAsc(conversationId);
    }
}
