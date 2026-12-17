package com.govassist.backend.controller;

import com.govassist.backend.dto.ProfileResponse;
import com.govassist.backend.dto.UpdateProfileRequest;
import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.service.UserProfileService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * The authenticated user's own profile. There is no id in the URL or body:
 * whose profile is read or changed is decided solely by the JWT.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserProfileService userProfileService;

    public ProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    /** Returns the profile, creating it from the token's claims on first use. */
    @GetMapping
    public ResponseEntity<ProfileResponse> get(@AuthenticationPrincipal Jwt jwt) {

        UserProfile profile = userProfileService.getOrCreate(jwt);

        return ResponseEntity.ok(ProfileResponse.from(profile));
    }

    @PutMapping
    public ResponseEntity<ProfileResponse> update(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        if (request.getName() == null && request.getEmail() == null) {
            throw new IllegalArgumentException(
                    "Provide at least one of: name, email.");
        }

        UserProfile current = userProfileService.getOrCreate(jwt);

        UserProfile updated = userProfileService.update(
                current.getId(), request.getName(), request.getEmail());

        return ResponseEntity.ok(ProfileResponse.from(updated));
    }
}
