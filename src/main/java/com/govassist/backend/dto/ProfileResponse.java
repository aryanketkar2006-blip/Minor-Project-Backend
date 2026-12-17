package com.govassist.backend.dto;

import com.govassist.backend.entity.UserProfile;

import java.util.UUID;

/** The authenticated user's profile. */
public record ProfileResponse(UUID id, String name, String email) {

    public static ProfileResponse from(UserProfile profile) {
        return new ProfileResponse(profile.getId(), profile.getFullName(), profile.getEmail());
    }
}
