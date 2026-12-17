package com.govassist.backend.repository;

import com.govassist.backend.entity.SavedScheme;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedSchemeRepository
        extends JpaRepository<SavedScheme, UUID> {

    List<SavedScheme> findByUser_IdOrderBySavedOnDesc(UUID userId, Pageable pageable);

    /** Ownership-enforcing lookup; see {@code ConversationRepository#findByIdAndUser_Id}. */
    Optional<SavedScheme> findByIdAndUser_Id(UUID id, UUID userId);

    Optional<SavedScheme> findByUser_IdAndSchemeKey(UUID userId, String schemeKey);
}
