package com.govassist.backend.dto;

import java.util.List;

/**
 * Language codes accepted by the RAG service. Lowercase only.
 *
 * <p>Marathi must be sent explicitly as {@code mr}: automatic detection cannot
 * reliably tell Hindi and Marathi apart because both use Devanagari script.
 */
public final class SupportedLanguages {

    public static final String REGEX = "auto|en|hi|mr|gu";

    public static final String MESSAGE =
            "language must be exactly one of: auto, en, hi, mr, gu (lowercase), "
                    + "or be omitted (defaults to auto).";

    public static final List<String> CODES = List.of("auto", "en", "hi", "mr", "gu");

    private SupportedLanguages() {
    }

    /** @return true when {@code language} is exactly one of {@link #CODES}. */
    public static boolean isSupported(String language) {
        return language != null && CODES.contains(language);
    }
}
