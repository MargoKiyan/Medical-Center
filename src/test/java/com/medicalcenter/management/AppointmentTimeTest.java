package com.medicalcenter.management;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppointmentTimeTest {
    @Test void winterAndSummerAreConvertedUsingKyivRules(){assertEquals(Instant.parse("2032-01-05T07:00:00Z"),AppointmentService.range(LocalDateTime.of(2032,1,5,9,0),Duration.ofMinutes(30))[0]);assertEquals(Instant.parse("2032-07-05T06:00:00Z"),AppointmentService.range(LocalDateTime.of(2032,7,5,9,0),Duration.ofMinutes(30))[0]);}
    @Test void gapsAndOverlapsAreRejected(){var spring=LocalDate.of(2032,3,1).with(java.time.temporal.TemporalAdjusters.lastInMonth(DayOfWeek.SUNDAY));var autumn=LocalDate.of(2032,10,1).with(java.time.temporal.TemporalAdjusters.lastInMonth(DayOfWeek.SUNDAY));assertThrows(IllegalArgumentException.class,()->AppointmentService.range(spring.atTime(3,30),Duration.ofMinutes(30)));assertThrows(IllegalArgumentException.class,()->AppointmentService.range(autumn.atTime(3,30),Duration.ofMinutes(30)));}
    @Test void precisionAndMidnightAreValidated(){assertThrows(IllegalArgumentException.class,()->AppointmentService.range(LocalDateTime.of(2032,1,5,9,0,0,1),Duration.ofMinutes(30)));assertThrows(ManagementException.class,()->AppointmentService.range(LocalDateTime.of(2032,1,5,23,45),Duration.ofMinutes(30)));}
}
