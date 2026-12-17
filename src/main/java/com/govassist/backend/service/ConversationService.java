package com.govassist.backend.service;

import com.govassist.backend.dto.ConversationDetailResponse;
import com.govassist.backend.dto.ConversationSummaryResponse;
import com.govassist.backend.dto.MessageResponse;
import com.govassist.backend.entity.Conversation;
import com.govassist.backend.exception.ResourceAccessDeniedException;
import com.govassist.backend.repository.ChatMessageRepository;
import com.govassist.backend.repository.ConversationRepository;
import com.govassist.backend.repository.UserProfileRepository;
import com.govassist.backend.util.TextUtils;
import com.govassist.backend.util.TimeUtils;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Conversation CRUD. Every operation is scoped to the calling user's id, which
 * controllers take from the verified JWT, never from request parameters.
 */
@Service
public class ConversationService {

    public static final String DEFAULT_TITLE = "New conversation";
    public static final int DEFAULT_LIMIT = 50;
    public static final int MAX_LIMIT = 200;

    private static final String NOT_ACCESSIBLE =
            "Conversation not found or not accessible with your credentials.";

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserProfileRepository userProfileRepository;

    public ConversationService(
            ConversationRepository conversationRepository,
            ChatMessageRepository chatMessageRepository,
            UserProfileRepository userProfileRepository) {

        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.userProfileRepository = userProfileRepository;
    }

    @Transactional
    public ConversationSummaryResponse create(UUID userId, String title) {

        Conversation conversation = new Conversation();
        conversation.setUser(userProfileRepository.getReferenceById(userId));

        String cleaned = TextUtils.blankToNull(title);
        conversation.setTitle(cleaned != null ? cleaned : DEFAULT_TITLE);

        return toSummary(conversationRepository.save(conversation));
    }

    /** The user's conversations, most recently updated first. */
    @Transactional(readOnly = true)
    public List<ConversationSummaryResponse> list(UUID userId, Integer limit) {

        int size = limit == null
                ? DEFAULT_LIMIT
                : Math.max(1, Math.min(limit, MAX_LIMIT));

        return conversationRepository
                .findByUser_IdOrderByUpdatedAtDesc(userId, PageRequest.of(0, size))
                .stream()
                .map(ConversationService::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConversationDetailResponse getDetail(UUID userId, UUID conversationId) {

        Conversation conversation = requireOwned(userId, conversationId);

        List<MessageResponse> messages = chatMessageRepository
                .findByConversation_IdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(MessageResponse::from)
                .toList();

        return new ConversationDetailResponse(
                conversation.getId(),
                conversation.getTitle(),
                TimeUtils.toInstant(conversation.getCreatedAt()),
                TimeUtils.toInstant(conversation.getUpdatedAt()),
                messages
        );
    }

    /** Deletes the conversation and all of its messages. */
    @Transactional
    public void delete(UUID userId, UUID conversationId) {

        Conversation conversation = requireOwned(userId, conversationId);

        // Messages reference the conversation, so they must go first.
        chatMessageRepository.deleteByConversation_Id(conversationId);
        conversationRepository.delete(conversation);
    }

    private Conversation requireOwned(UUID userId, UUID conversationId) {
        return conversationRepository.findByIdAndUser_Id(conversationId, userId)
                .orElseThrow(() -> new ResourceAccessDeniedException(NOT_ACCESSIBLE));
    }

    private static ConversationSummaryResponse toSummary(Conversation conversation) {
        return new ConversationSummaryResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getLastMessage(),
                TimeUtils.toInstant(conversation.getUpdatedAt())
        );
    }
}
