package com.govassist.backend.service;

import com.govassist.backend.dto.SaveSchemeRequest;
import com.govassist.backend.dto.SavedSchemeResponse;
import com.govassist.backend.entity.SavedScheme;
import com.govassist.backend.exception.ResourceAccessDeniedException;
import com.govassist.backend.repository.SavedSchemeRepository;
import com.govassist.backend.repository.UserProfileRepository;
import com.govassist.backend.util.TextUtils;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Bookmarks. Every operation is scoped to the calling user's id from the JWT. */
@Service
public class SavedSchemeService {

    public static final int DEFAULT_LIMIT = 100;
    public static final int MAX_LIMIT = 200;

    private static final String NOT_ACCESSIBLE =
            "Saved scheme not found or not accessible with your credentials.";

    private final SavedSchemeRepository savedSchemeRepository;
    private final UserProfileRepository userProfileRepository;

    public SavedSchemeService(
            SavedSchemeRepository savedSchemeRepository,
            UserProfileRepository userProfileRepository) {

        this.savedSchemeRepository = savedSchemeRepository;
        this.userProfileRepository = userProfileRepository;
    }

    /** Result of {@link #save}: the bookmark and whether this call created it. */
    public record SaveOutcome(SavedSchemeResponse scheme, boolean created) {
    }

    /**
     * Saves a bookmark. Saving the same scheme (same name and state, ignoring
     * case and extra spaces) again is idempotent: the existing bookmark is
     * returned with {@code created = false}.
     */
    @Transactional
    public SaveOutcome save(UUID userId, SaveSchemeRequest request) {

        String schemeName = request.getSchemeName().strip();
        String state = TextUtils.blankToNull(request.getState());
        String key = SavedScheme.keyFor(schemeName, state);

        Optional<SavedScheme> existing =
                savedSchemeRepository.findByUser_IdAndSchemeKey(userId, key);

        if (existing.isPresent()) {
            return new SaveOutcome(SavedSchemeResponse.from(existing.get()), false);
        }

        SavedScheme scheme = new SavedScheme();
        scheme.setUser(userProfileRepository.getReferenceById(userId));
        scheme.setSchemeName(schemeName);
        scheme.setState(state);
        scheme.setTitle(TextUtils.blankToNull(request.getTitle()));
        scheme.setUrl(TextUtils.blankToNull(request.getUrl()));
        scheme.setSnippet(TextUtils.blankToNull(request.getSnippet()));
        scheme.setSchemeKey(key);

        // If two identical requests race past the check above, the unique
        // constraint rejects the second; GlobalExceptionHandler turns that into 409.
        return new SaveOutcome(
                SavedSchemeResponse.from(savedSchemeRepository.saveAndFlush(scheme)),
                true
        );
    }

    /** The user's bookmarks, newest first. */
    @Transactional(readOnly = true)
    public List<SavedSchemeResponse> list(UUID userId, Integer limit) {

        int size = limit == null
                ? DEFAULT_LIMIT
                : Math.max(1, Math.min(limit, MAX_LIMIT));

        return savedSchemeRepository
                .findByUser_IdOrderBySavedOnDesc(userId, PageRequest.of(0, size))
                .stream()
                .map(SavedSchemeResponse::from)
                .toList();
    }

    @Transactional
    public void delete(UUID userId, UUID savedSchemeId) {

        SavedScheme scheme = savedSchemeRepository.findByIdAndUser_Id(savedSchemeId, userId)
                .orElseThrow(() -> new ResourceAccessDeniedException(NOT_ACCESSIBLE));

        savedSchemeRepository.delete(scheme);
    }
}
