package com.govassist.backend.dto;

import com.govassist.backend.entity.SavedScheme;

import java.time.Instant;
import java.util.UUID;

/** A bookmarked scheme belonging to the authenticated user. */
public record SavedSchemeResponse(
        UUID id,
        String schemeName,
        String state,
        String title,
        String url,
        String snippet,
        Instant savedOn
) {

    public static SavedSchemeResponse from(SavedScheme scheme) {
        return new SavedSchemeResponse(
                scheme.getId(),
                scheme.getSchemeName(),
                scheme.getState(),
                scheme.getTitle(),
                scheme.getUrl(),
                scheme.getSnippet(),
                scheme.getSavedOn()
        );
    }
}
