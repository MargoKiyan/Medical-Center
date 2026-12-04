package com.medicalcenter.management;

import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class DoctorScheduleTimeTest {
    @Test void winterAndSummerOffsetsAreDeterminedByZoneRules() {
        assertEquals(Instant.parse("2026-01-15T07:00:00Z"),DoctorScheduleService.toRange(LocalDate.of(2026,1,15),LocalTime.of(9,0),LocalTime.of(10,0))[0]);
        assertEquals(Instant.parse("2026-07-15T06:00:00Z"),DoctorScheduleService.toRange(LocalDate.of(2026,7,15),LocalTime.of(9,0),LocalTime.of(10,0))[0]);
    }
    @Test void springGapIsRejected() {assertThrows(IllegalArgumentException.class,()->DoctorScheduleService.toRange(LocalDate.of(2026,3,29),LocalTime.of(3,30),LocalTime.of(4,30)));}
    @Test void autumnOverlapIsRejected() {assertThrows(IllegalArgumentException.class,()->DoctorScheduleService.toRange(LocalDate.of(2026,10,25),LocalTime.of(3,30),LocalTime.of(4,30)));}
    @Test void crossingTransitionIsRejected() {assertThrows(IllegalArgumentException.class,()->DoctorScheduleService.toRange(LocalDate.of(2026,3,29),LocalTime.of(2,0),LocalTime.of(5,0)));}
}
