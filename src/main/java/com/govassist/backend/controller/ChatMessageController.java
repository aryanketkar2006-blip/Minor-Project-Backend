
package com.govassist.backend.controller;

import com.govassist.backend.entity.ChatMessage;
import com.govassist.backend.service.ChatMessageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations/{conversationId}/messages")
public class ChatMessageController {

    private final ChatMessageService chatMessageService;

    public ChatMessageController(ChatMessageService chatMessageService) {
        this.chatMessageService = chatMessageService;
    }

    @GetMapping
    public ResponseEntity<List<ChatMessage>> getMessages(
            @PathVariable UUID conversationId) {

        return ResponseEntity.ok(
                chatMessageService.getConversationMessages(conversationId)
        );
    }
}
