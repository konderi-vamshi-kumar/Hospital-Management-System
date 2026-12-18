package com.hospitalmanagement.util;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class UtcTimestamp {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                    .withZone(ZoneOffset.UTC);

    private UtcTimestamp() {
    }

    public static String now() {
        return format(Instant.now());
    }

    public static String after(Duration duration) {
        return format(Instant.now().plus(duration));
    }

    private static String format(Instant instant) {
        return FORMATTER.format(instant);
    }
}
