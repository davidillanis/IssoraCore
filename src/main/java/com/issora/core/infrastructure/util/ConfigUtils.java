package com.issora.core.infrastructure.util;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class ConfigUtils {
    public static final ZoneId PERU_ZONE = ZoneId.of("America/Lima");

    public static ZonedDateTime nowZoned() {
        return ZonedDateTime.now(PERU_ZONE);
    }

    public static LocalDateTime nowLocal() {
        return LocalDateTime.now(PERU_ZONE);
    }

    public static Clock getPeruClock() {
        return Clock.system(PERU_ZONE);
    }
}