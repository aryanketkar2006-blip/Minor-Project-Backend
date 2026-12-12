
package com.govassist.backend.controller;

import com.govassist.backend.entity.Conversation;
import com.govassist.backend.service.ConversationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    public ResponseEntity<List<Conversation>> getConversations(
            @RequestParam UUID userId) {

        return ResponseEntity.ok(
                conversationService.getUserConversations(userId)
        );
    }
}
