package com.govassist.backend.service;

import com.govassist.backend.dto.ChatResponse;
import com.govassist.backend.dto.RagChatHistoryMessage;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates one chat turn:
 * <ol>
 *   <li>work out the RAG history (server-side if continuing a stored conversation),</li>
 *   <li>call the RAG service,</li>
 *   <li>store the question and the answer together.</li>
 * </ol>
 *
 * <p>This class is intentionally <strong>not</strong> transactional. The RAG call can
 * take a minute (cold start, translation), and no database connection or
 * transaction may be held open meanwhile. Persistence happens afterwards in one
 * short transaction inside {@link ChatMessageService#recordExchange}; if RAG
 * fails nothing is stored, so a retry never leaves an unanswered question behind.
 */
@Service
public class ChatService {

    /** The RAG service only uses the last 6 history messages, so send no more. */
    static final int RAG_HISTORY_LIMIT = 6;

    private final RagService ragService;
    private final ChatMessageService chatMessageService;

    public ChatService(RagService ragService, ChatMessageService chatMessageService) {
        this.ragService = ragService;
        this.chatMessageService = chatMessageService;
    }

    /**
     * @param userId  id from the verified JWT (never from the request body)
     * @param request validated request; {@code conversationId} optional
     * @throws com.govassist.backend.exception.ResourceAccessDeniedException if
     *         {@code conversationId} is unknown or belongs to another user
     */
    public ChatResponse chat(UUID userId, RagChatRequest request) {

        UUID conversationId = request.getConversationId();

        List<RagChatHistoryMessage> history;

        if (conversationId != null) {
            // Continuing a stored conversation: history comes from our database
            // (this also performs the ownership check before RAG is called).
            // Any history the client sent is ignored.
            history = chatMessageService.recentHistory(userId, conversationId, RAG_HISTORY_LIMIT);
        } else {
            // Backwards-compatible stateless call: use the client's history as before.
            history = request.getHistory() == null ? List.of() : request.getHistory();
        }

        RagChatRequest outbound = new RagChatRequest(
                request.getQuestion(),
                history,
                request.getSchemeName(),
                request.getState(),
                request.getLanguage()
        );

        LocalDateTime askedAt = LocalDateTime.now();

        RagChatResponse answer = ragService.chat(outbound);

        UUID storedIn = chatMessageService.recordExchange(
                userId, conversationId, request.getQuestion(), answer, askedAt);

        return ChatResponse.from(answer, storedIn);
    }
}
