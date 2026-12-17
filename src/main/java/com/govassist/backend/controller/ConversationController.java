package com.govassist.backend.controller;

import com.govassist.backend.dto.ConversationDetailResponse;
import com.govassist.backend.dto.ConversationSummaryResponse;
import com.govassist.backend.dto.CreateConversationRequest;
import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.service.ConversationService;
import com.govassist.backend.service.UserProfileService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * The caller's own conversations. The owner is always the user in the JWT;
 * the former {@code ?userId=} query parameter (which let anyone read anyone's
 * conversations) no longer exists, and sending it has no effect.
 */
@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;
    private final UserProfileService userProfileService;

    public ConversationController(
            ConversationService conversationService,
            UserProfileService userProfileService) {

        this.conversationService = conversationService;
        this.userProfileService = userProfileService;
    }

    @GetMapping
    public ResponseEntity<List<ConversationSummaryResponse>> list(
            @RequestParam(required = false) Integer limit,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        return ResponseEntity.ok(conversationService.list(user.getId(), limit));
    }

    @PostMapping
    public ResponseEntity<ConversationSummaryResponse> create(
            @Valid @RequestBody(required = false) CreateConversationRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        String title = request == null ? null : request.getTitle();
        ConversationSummaryResponse created = conversationService.create(user.getId(), title);

        return ResponseEntity
                .created(URI.create("/api/conversations/" + created.id()))
                .body(created);
    }

    @GetMapping("/{convId}")
    public ResponseEntity<ConversationDetailResponse> get(
            @PathVariable UUID convId,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        return ResponseEntity.ok(conversationService.getDetail(user.getId(), convId));
    }

    @DeleteMapping("/{convId}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID convId,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        conversationService.delete(user.getId(), convId);

        return ResponseEntity.noContent().build();
    }
}
