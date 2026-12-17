package com.govassist.backend.controller;

import com.govassist.backend.dto.SaveSchemeRequest;
import com.govassist.backend.dto.SavedSchemeResponse;
import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.service.SavedSchemeService;
import com.govassist.backend.service.SavedSchemeService.SaveOutcome;
import com.govassist.backend.service.UserProfileService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** The caller's bookmarked schemes. */
@RestController
@RequestMapping("/api/saved-schemes")
public class SavedSchemeController {

    private final SavedSchemeService savedSchemeService;
    private final UserProfileService userProfileService;

    public SavedSchemeController(
            SavedSchemeService savedSchemeService,
            UserProfileService userProfileService) {

        this.savedSchemeService = savedSchemeService;
        this.userProfileService = userProfileService;
    }

    /** 201 when a new bookmark is created, 200 when the scheme was already saved. */
    @PostMapping
    public ResponseEntity<SavedSchemeResponse> save(
            @Valid @RequestBody SaveSchemeRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        SaveOutcome outcome = savedSchemeService.save(user.getId(), request);

        HttpStatus status = outcome.created() ? HttpStatus.CREATED : HttpStatus.OK;

        return ResponseEntity.status(status).body(outcome.scheme());
    }

    @GetMapping
    public ResponseEntity<List<SavedSchemeResponse>> list(
            @RequestParam(required = false) Integer limit,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        return ResponseEntity.ok(savedSchemeService.list(user.getId(), limit));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile user = userProfileService.getOrCreate(jwt);

        savedSchemeService.delete(user.getId(), id);

        return ResponseEntity.noContent().build();
    }
}
