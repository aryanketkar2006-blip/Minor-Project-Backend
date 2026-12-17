package com.govassist.backend.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Time conversion helpers.
 *
 * <p>The pre-existing entities store {@link LocalDateTime} values created with
 * {@code LocalDateTime.now()}, i.e. in the JVM's default zone. API responses
 * expose absolute {@link Instant}s (ISO-8601 with a trailing "Z") so the
 * frontend never has to guess the server's time zone.
 */
public final class TimeUtils {

    private TimeUtils() {
    }

    public static Instant toInstant(LocalDateTime value) {
        return value == null ? null : value.atZone(ZoneId.systemDefault()).toInstant();
    }
}
