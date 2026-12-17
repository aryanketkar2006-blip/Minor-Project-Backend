package com.govassist.backend.controller;

import com.govassist.backend.dto.MessageResponse;
import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.service.ChatMessageService;
import com.govassist.backend.service.UserProfileService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Messages of one of the caller's conversations. Kept for existing clients;
 * {@code GET /api/conversations/{id}} returns the same messages together with
 * the conversation details.
 */
@RestController
@RequestMapping("/api/conversations/{conversationId}/messages")
public class ChatMessageController {

    private final ChatMessageService chatMessageService;
    private final UserProfileService userProfileService;

    public ChatMessageController(
            ChatMessageService chatMessageService,
            UserProfileService userProfileService) {

        this.chatMessageService = chatMessageService;
        this.userProfileService = userProfileService;
    }

    @GetMapping
    public ResponseEntity<List<MessageResponse>> getMessages(
            @PathVariable UUID conversationId,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        return ResponseEntity.ok(
                chatMessageService.getMessages(user.getId(), conversationId)
        );
    }
}
