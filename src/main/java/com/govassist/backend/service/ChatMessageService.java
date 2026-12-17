package com.govassist.backend.service;

import com.govassist.backend.dto.MessageResponse;
import com.govassist.backend.dto.RagChatHistoryMessage;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagSource;
import com.govassist.backend.entity.ChatMessage;
import com.govassist.backend.entity.ChatMessageSource;
import com.govassist.backend.entity.Conversation;
import com.govassist.backend.exception.ResourceAccessDeniedException;
import com.govassist.backend.repository.ChatMessageRepository;
import com.govassist.backend.repository.ConversationRepository;
import com.govassist.backend.repository.UserProfileRepository;
import com.govassist.backend.util.TextUtils;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Reads and writes chat messages. Every method that takes a conversation id
 * also takes the caller's user id and enforces ownership in the query itself.
 */
@Service
public class ChatMessageService {

    /** RAG rejects history items longer than this (HTTP 422), so we trim. */
    static final int RAG_HISTORY_CONTENT_LIMIT = 4000;

    static final int TITLE_MAX_LENGTH = 80;
    static final int LAST_MESSAGE_MAX_LENGTH = 200;

    private static final String NOT_ACCESSIBLE =
            "Conversation not found or not accessible with your credentials.";

    private final ChatMessageRepository chatMessageRepository;
    private final ConversationRepository conversationRepository;
    private final UserProfileRepository userProfileRepository;

    public ChatMessageService(
            ChatMessageRepository chatMessageRepository,
            ConversationRepository conversationRepository,
            UserProfileRepository userProfileRepository) {

        this.chatMessageRepository = chatMessageRepository;
        this.conversationRepository = conversationRepository;
        this.userProfileRepository = userProfileRepository;
    }

    public ChatMessage save(ChatMessage message) {
        return chatMessageRepository.save(message);
    }

    /** All messages of one of the user's own conversations, oldest first. */
    @Transactional(readOnly = true)
    public List<MessageResponse> getMessages(UUID userId, UUID conversationId) {

        requireOwned(userId, conversationId);

        return chatMessageRepository
                .findByConversation_IdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(MessageResponse::from)
                .toList();
    }

    /**
     * The last {@code limit} messages of the user's own conversation, oldest
     * first, shaped for the RAG {@code history} field (content capped at 4,000
     * characters per item).
     */
    @Transactional(readOnly = true)
    public List<RagChatHistoryMessage> recentHistory(UUID userId, UUID conversationId, int limit) {

        requireOwned(userId, conversationId);

        List<ChatMessage> newestFirst = new ArrayList<>(
                chatMessageRepository.findByConversation_IdOrderByCreatedAtDesc(
                        conversationId, PageRequest.of(0, limit)));

        Collections.reverse(newestFirst);

        return newestFirst.stream()
                .map(message -> new RagChatHistoryMessage(
                        message.getRole(),
                        TextUtils.truncate(message.getContent(), RAG_HISTORY_CONTENT_LIMIT)))
                .toList();
    }

    /**
     * Stores one question/answer exchange atomically: either both messages (and
     * the conversation, if new) are saved, or nothing is.
     *
     * @param conversationId existing conversation of {@code userId}, or {@code null}
     *                       to start a new one titled after the question
     * @param askedAt        when the question was received; the user message is
     *                       stamped with it so ordering survives a slow RAG call
     * @return the id of the conversation the exchange was stored in
     */
    @Transactional
    public UUID recordExchange(
            UUID userId,
            UUID conversationId,
            String question,
            RagChatResponse answer,
            LocalDateTime askedAt) {

        Conversation conversation;

        if (conversationId == null) {
            conversation = new Conversation();
            conversation.setUser(userProfileRepository.getReferenceById(userId));
            conversation.setTitle(TextUtils.preview(question, TITLE_MAX_LENGTH));
        } else {
            conversation = requireOwned(userId, conversationId);
        }

        LocalDateTime questionTime = askedAt.truncatedTo(ChronoUnit.MICROS);
        LocalDateTime answerTime = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        if (!answerTime.isAfter(questionTime)) {
            // Keep the answer strictly after the question so history order is stable.
            answerTime = questionTime.plus(1, ChronoUnit.MICROS);
        }

        ChatMessage userMessage = new ChatMessage();
        userMessage.setConversation(conversation);
        userMessage.setRole(ChatMessage.ROLE_USER);
        userMessage.setContent(question);
        userMessage.setCreatedAt(questionTime);

        ChatMessage assistantMessage = new ChatMessage();
        assistantMessage.setConversation(conversation);
        assistantMessage.setRole(ChatMessage.ROLE_ASSISTANT);
        assistantMessage.setContent(answer.getAnswer());
        assistantMessage.setGrounded(answer.isGrounded());
        assistantMessage.setSources(toStoredSources(answer.getSources()));
        assistantMessage.setCreatedAt(answerTime);

        conversation.setLastMessage(
                TextUtils.preview(answer.getAnswer(), LAST_MESSAGE_MAX_LENGTH));
        conversation.touch();

        // New conversation -> persisted; existing (managed) conversation -> no-op merge.
        Conversation saved = conversationRepository.save(conversation);

        chatMessageRepository.save(userMessage);
        chatMessageRepository.save(assistantMessage);

        return saved.getId();
    }

    private Conversation requireOwned(UUID userId, UUID conversationId) {
        return conversationRepository.findByIdAndUser_Id(conversationId, userId)
                .orElseThrow(() -> new ResourceAccessDeniedException(NOT_ACCESSIBLE));
    }

    /** Copies RAG sources into storable form, clamping to the column sizes. */
    private static List<ChatMessageSource> toStoredSources(List<RagSource> sources) {

        if (sources == null) {
            return List.of();
        }

        List<ChatMessageSource> stored = new ArrayList<>(sources.size());

        for (RagSource source : sources) {
            if (source == null) {
                continue;
            }

            ChatMessageSource copy = new ChatMessageSource();
            copy.setSourceId(source.getId());
            copy.setSchemeName(TextUtils.truncate(source.getSchemeName(), 255));
            copy.setState(TextUtils.truncate(source.getState(), 100));
            copy.setTitle(TextUtils.truncate(source.getTitle(), 500));
            copy.setUrl(TextUtils.truncate(source.getUrl(), 2048));
            copy.setPage(source.getPage());
            copy.setVerifiedOn(TextUtils.truncate(source.getVerifiedOn(), 50));
            copy.setSnippet(TextUtils.truncate(source.getSnippet(), 20000));
            stored.add(copy);
        }

        return stored;
    }
}
