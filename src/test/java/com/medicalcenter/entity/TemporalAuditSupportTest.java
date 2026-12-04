package com.medicalcenter.entity;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class TemporalAuditSupportTest {
    private final Instant created=Instant.parse("2026-01-01T00:00:00Z");
    private final Instant previous=Instant.parse("2026-01-01T00:00:01.123456Z");
    @Test void truncatesNanosecondsToMicroseconds() { assertEquals(previous,TemporalAuditSupport.normalize(Instant.parse("2026-01-01T00:00:01.123456789Z"))); }
    @Test void preservesNormalizedValue() { assertEquals(previous,TemporalAuditSupport.normalize(previous)); }
    @Test void doesNotRoundAtSecondBoundary() { assertEquals(Instant.parse("2026-01-01T00:00:00.999999Z"),TemporalAuditSupport.normalize(Instant.parse("2026-01-01T00:00:00.999999999Z"))); }
    @Test void advancesWhenClockAdvances() { var now=Instant.parse("2026-01-01T00:00:02.000000999Z"); assertEquals(Instant.parse("2026-01-01T00:00:02Z"),TemporalAuditSupport.nondecreasingUpdate(now,previous,created)); }
    @Test void keepsTimestampWhenClockIsEqual() { assertEquals(previous,TemporalAuditSupport.nondecreasingUpdate(previous,previous,created)); }
    @Test void keepsTimestampWhenClockMovesBackwards() { assertEquals(previous,TemporalAuditSupport.nondecreasingUpdate(created,previous,created)); }
    @Test void neverFallsBeforeCreatedAt() { assertEquals(previous,TemporalAuditSupport.nondecreasingUpdate(created,created,previous)); }
}
