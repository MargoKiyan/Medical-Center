package com.medicalcenter.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** Timestamp calculations for ORM lifecycle callbacks. */
public final class TemporalAuditSupport {
    private TemporalAuditSupport() {}

    public static Instant normalize(Instant instant) {
        return Objects.requireNonNull(instant, "instant").truncatedTo(ChronoUnit.MICROS);
    }

    public static Instant nondecreasingUpdate(Instant now, Instant previousUpdatedAt, Instant createdAt) {
        Instant result = normalize(now);
        Instant previous = Objects.requireNonNull(previousUpdatedAt, "previousUpdatedAt");
        Instant created = Objects.requireNonNull(createdAt, "createdAt");
        if (previous.isAfter(result)) result = previous;
        if (created.isAfter(result)) result = created;
        return normalize(result);
    }
}
