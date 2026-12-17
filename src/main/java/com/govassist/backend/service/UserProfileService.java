package com.govassist.backend.service;

import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.exception.InvalidTokenClaimsException;
import com.govassist.backend.exception.ResourceAccessDeniedException;
import com.govassist.backend.exception.ResourceConflictException;
import com.govassist.backend.repository.UserProfileRepository;
import com.govassist.backend.util.TextUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Owns the {@link UserProfile} rows.
 *
 * <p>The user's identity is <em>always</em> the {@code sub} claim of the verified
 * Supabase JWT. Credentials stay in Supabase Auth; only name and e-mail are
 * stored here. This service is deliberately not {@code @Transactional}: each
 * repository call is its own short transaction, which lets
 * {@link #getOrCreate(Jwt)} recover from a concurrent first-login race.
 */
@Service
public class UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileService.class);

    /** Matches the {@code full_name} column length. */
    private static final int MAX_NAME_LENGTH = 100;

    /** Reserved TLD (RFC 2606): can never collide with a real address. */
    private static final String PLACEHOLDER_EMAIL_DOMAIN = "@no-email.invalid";

    private final UserProfileRepository userProfileRepository;

    public UserProfileService(UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    public Optional<UserProfile> findById(UUID userId) {
        return userProfileRepository.findById(userId);
    }

    public Optional<UserProfile> findByEmail(String email) {
        return userProfileRepository.findByEmail(email);
    }

    public UserProfile save(UserProfile userProfile) {
        return userProfileRepository.save(userProfile);
    }

    /**
     * Returns the profile of the user identified by the (already verified) JWT,
     * creating it on first sight. Idempotent and safe to call on every request:
     * an existing profile is returned untouched, so values the user edited via
     * {@code PUT /api/profile} are never overwritten by token claims.
     *
     * @throws InvalidTokenClaimsException if {@code sub} is missing or not a UUID
     */
    public UserProfile getOrCreate(Jwt jwt) {

        UUID userId = parseUserId(jwt);

        Optional<UserProfile> existing = userProfileRepository.findById(userId);
        if (existing.isPresent()) {
            return existing.get();
        }

        String email = normaliseEmail(jwt.getClaimAsString("email"));
        String name = extractName(jwt);

        try {

            return userProfileRepository.saveAndFlush(
                    newProfile(userId, email != null ? email : placeholderEmail(userId), name)
            );

        } catch (DataIntegrityViolationException ex) {

            // Either another request of the same user created the row a moment ago ...
            Optional<UserProfile> raced = userProfileRepository.findById(userId);
            if (raced.isPresent()) {
                return raced.get();
            }

            // ... or the e-mail is already held by a different profile. Never lock
            // the user out of the app over that: fall back to a placeholder address.
            log.warn("E-mail from token is already used by another profile; "
                    + "creating profile {} with a placeholder e-mail", userId);

            return userProfileRepository.saveAndFlush(
                    newProfile(userId, placeholderEmail(userId), name)
            );
        }
    }

    /**
     * Updates the current user's own profile. {@code null} means "leave unchanged".
     *
     * @throws IllegalArgumentException      if a provided value is blank (HTTP 400)
     * @throws ResourceConflictException     if the e-mail belongs to another profile (HTTP 409)
     * @throws ResourceAccessDeniedException if the profile does not exist
     */
    public UserProfile update(UUID userId, String name, String email) {

        UserProfile profile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new ResourceAccessDeniedException(
                        "Profile not found for the authenticated user."));

        if (name != null) {
            String cleaned = TextUtils.blankToNull(name);
            if (cleaned == null) {
                throw new IllegalArgumentException("name must not be blank.");
            }
            profile.setFullName(cleaned);
        }

        if (email != null) {
            String cleaned = normaliseEmail(email);
            if (cleaned == null) {
                throw new IllegalArgumentException("email must not be blank.");
            }

            userProfileRepository.findByEmail(cleaned)
                    .filter(other -> !other.getId().equals(userId))
                    .ifPresent(other -> {
                        throw new ResourceConflictException(
                                "That e-mail address is already in use.");
                    });

            profile.setEmail(cleaned);
        }

        try {
            return userProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceConflictException("That e-mail address is already in use.");
        }
    }

    private static UserProfile newProfile(UUID userId, String email, String name) {
        UserProfile profile = new UserProfile();
        profile.setId(userId);
        profile.setEmail(email);
        profile.setFullName(name);
        return profile;
    }

    private static UUID parseUserId(Jwt jwt) {
        String subject = jwt == null ? null : jwt.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new InvalidTokenClaimsException("Token has no subject.");
        }
        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException ex) {
            throw new InvalidTokenClaimsException("Token subject is not a valid user id.");
        }
    }

    private static String placeholderEmail(UUID userId) {
        return userId + PLACEHOLDER_EMAIL_DOMAIN;
    }

    private static String normaliseEmail(String email) {
        String cleaned = TextUtils.blankToNull(email);
        return cleaned == null ? null : cleaned.toLowerCase(Locale.ROOT);
    }

    /** Supabase puts a display name in {@code user_metadata.full_name} (or {@code name}). */
    private static String extractName(Jwt jwt) {
        String name = null;

        try {
            Map<String, Object> metadata = jwt.getClaimAsMap("user_metadata");
            if (metadata != null) {
                name = asString(metadata.get("full_name"));
                if (name == null) {
                    name = asString(metadata.get("name"));
                }
            }
        } catch (RuntimeException ex) {
            // A malformed optional claim must never block login.
            name = null;
        }

        if (name == null) {
            name = TextUtils.blankToNull(jwt.getClaimAsString("name"));
        }

        return TextUtils.truncate(name, MAX_NAME_LENGTH);
    }

    private static String asString(Object value) {
        return value instanceof String text ? TextUtils.blankToNull(text) : null;
    }
}
