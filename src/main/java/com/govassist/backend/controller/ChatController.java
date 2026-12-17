package com.govassist.backend.controller;

import com.govassist.backend.dto.ChatResponse;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.service.ChatService;
import com.govassist.backend.service.UserProfileService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final UserProfileService userProfileService;

    public ChatController(ChatService chatService, UserProfileService userProfileService) {
        this.chatService = chatService;
        this.userProfileService = userProfileService;
    }

    /**
     * Asks the RAG service a question and stores the exchange in the caller's
     * conversation (a new one unless {@code conversationId} is given).
     */
    @PostMapping
    public ResponseEntity<ChatResponse> chat(
            @Valid @RequestBody RagChatRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UserProfile user = userProfileService.getOrCreate(jwt);

        return ResponseEntity.ok(chatService.chat(user.getId(), request));
    }
}
