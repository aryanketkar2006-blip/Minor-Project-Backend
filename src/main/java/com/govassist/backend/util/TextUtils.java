package com.govassist.backend.util;

/**
 * Small, null-safe text helpers.
 *
 * <p>All limits are measured in Unicode <em>code points</em>, not UTF-16 chars,
 * so truncation never splits a surrogate pair (e.g. an emoji). Devanagari and
 * Gujarati letters are single BMP code points, so they truncate cleanly too.
 */
public final class TextUtils {

    private static final String ELLIPSIS = "\u2026";

    private TextUtils() {
    }

    /**
     * Hard-cuts {@code text} to at most {@code maxCodePoints} code points.
     *
     * @return the same instance when no cut is needed; {@code null} for {@code null}
     */
    public static String truncate(String text, int maxCodePoints) {
        if (text == null) {
            return null;
        }
        if (maxCodePoints < 0) {
            throw new IllegalArgumentException("maxCodePoints must not be negative.");
        }
        if (text.codePointCount(0, text.length()) <= maxCodePoints) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, maxCodePoints));
    }

    /**
     * Builds a single-line preview: whitespace collapsed, trimmed, and cut to
     * {@code maxCodePoints} (the ellipsis counts toward the limit).
     */
    public static String preview(String text, int maxCodePoints) {
        if (text == null) {
            return null;
        }
        if (maxCodePoints < 1) {
            throw new IllegalArgumentException("maxCodePoints must be at least 1.");
        }
        String normalised = text.strip().replaceAll("\\s+", " ");
        if (normalised.codePointCount(0, normalised.length()) <= maxCodePoints) {
            return normalised;
        }
        return truncate(normalised, maxCodePoints - 1).stripTrailing() + ELLIPSIS;
    }

    /** @return {@code null} when {@code text} is null or blank, otherwise the stripped text. */
    public static String blankToNull(String text) {
        if (text == null) {
            return null;
        }
        String stripped = text.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
