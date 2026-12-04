package com.medicalcenter.management;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StatisticsRangeTest {
    @Test void accepts366InclusiveCalendarDays(){assertDoesNotThrow(()->new StatisticsService.Range(LocalDate.of(2028,1,1),LocalDate.of(2028,12,31)));}
    @Test void rejectsMoreThan366DaysAndInvertedRange(){assertThrows(IllegalArgumentException.class,()->new StatisticsService.Range(LocalDate.of(2028,1,1),LocalDate.of(2029,1,1)));assertThrows(IllegalArgumentException.class,()->new StatisticsService.Range(LocalDate.of(2028,1,2),LocalDate.of(2028,1,1)));}
}
