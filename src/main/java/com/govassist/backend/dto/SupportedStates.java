package com.govassist.backend.dto;

import java.util.List;

/**
 * The six states the RAG service has indexed data for.
 *
 * <p>Values are exact, case-sensitive labels supplied by the RAG team. They are
 * never normalised or guessed: an unknown value is rejected with HTTP 400. To
 * search across all states, omit {@code state} entirely (do not send "All").
 *
 * <p>{@link #REGEX} must stay a compile-time constant so it can be used in
 * {@code @Pattern(regexp = ...)}. {@code SupportedValuesTest} fails if
 * {@link #REGEX} and {@link #NAMES} ever drift apart.
 */
public final class SupportedStates {

    public static final String REGEX =
            "Madhya Pradesh|Gujarat|Maharashtra|Uttar Pradesh|Rajasthan|Chhattisgarh";

    public static final String MESSAGE =
            "state must be exactly one of: Madhya Pradesh, Gujarat, Maharashtra, "
                    + "Uttar Pradesh, Rajasthan, Chhattisgarh (case-sensitive), "
                    + "or be omitted to search all states.";

    public static final List<String> NAMES = List.of(
            "Madhya Pradesh",
            "Gujarat",
            "Maharashtra",
            "Uttar Pradesh",
            "Rajasthan",
            "Chhattisgarh"
    );

    private SupportedStates() {
    }

    /** @return true when {@code state} is exactly one of {@link #NAMES}. */
    public static boolean isSupported(String state) {
        return state != null && NAMES.contains(state);
    }
}
