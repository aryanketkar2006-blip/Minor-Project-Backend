
package com.govassist.backend.dto;

import java.util.List;

/**
 * The ten states the RAG service has indexed data for.
 *
 * <p>Values are exact and case-sensitive. Unknown values are rejected
 * with HTTP 400. To search across all states, omit the state field
 * entirely (do not send "All").
 *
 * <p>REGEX must remain a compile-time constant for use in
 * @Pattern(regexp = ...).
 */
public final class SupportedStates {

    public static final String REGEX =
            "^(Madhya Pradesh|Gujarat|Maharashtra|Uttar Pradesh|Rajasthan|"
                    + "Chhattisgarh|Delhi|Haryana|Jharkhand|Uttarakhand)$";

    public static final String MESSAGE =
            "state must be exactly one of: Madhya Pradesh, Gujarat, "
                    + "Maharashtra, Uttar Pradesh, Rajasthan, Chhattisgarh, "
                    + "Delhi, Haryana, Jharkhand, Uttarakhand "
                    + "(case-sensitive), or be omitted to search all states.";

    public static final List<String> NAMES = List.of(
            "Madhya Pradesh",
            "Gujarat",
            "Maharashtra",
            "Uttar Pradesh",
            "Rajasthan",
            "Chhattisgarh",
            "Delhi",
            "Haryana",
            "Jharkhand",
            "Uttarakhand"
    );

    private SupportedStates() {
        // Utility class; prevent instantiation.
    }

    /**
     * @return true when state is exactly one of the supported states.
     */
    public static boolean isSupported(String state) {
        return state != null && NAMES.contains(state);
    }
}
