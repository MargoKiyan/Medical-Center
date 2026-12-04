package com.medicalcenter.management;

import java.time.*;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres")
class StatisticsPostgresTest extends MedicalRecordFixture {
    @DynamicPropertySource static void database(DynamicPropertyRegistry r){isolated(r);}
    @Autowired StatisticsService statistics;
    void admin(){SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("record_race_admin",null,List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));}
    @Test void aggregatesMatchIndependentSql(){admin();var day=LocalDate.of(2032,1,5);var summary=statistics.summary(day,day);long expected=jdbc.queryForObject("select count(*) from appointments where start_at >= ? and start_at < ?",Long.class,java.sql.Timestamp.from(day.atStartOfDay(ZoneId.of("Europe/Kyiv")).toInstant()),java.sql.Timestamp.from(day.plusDays(1).atStartOfDay(ZoneId.of("Europe/Kyiv")).toInstant()));assertEquals(expected,summary.appointments());assertEquals(1,summary.appointments());assertEquals(1,statistics.statuses(day,day).stream().filter(s->s.status().equals("IN_PROGRESS")).findFirst().orElseThrow().count());assertEquals(6,statistics.statuses(day,day).size());assertEquals(1,statistics.doctors(day,day,0,20).items().stream().filter(d->d.id()==doctorId).findFirst().orElseThrow().appointments());}
    @Test void noAppointmentsAndZeroValue(){admin();var d=LocalDate.of(2040,1,1);assertEquals(0,statistics.summary(d,d).appointments());assertEquals(0,statistics.completedValue(d,d).signum());assertTrue(statistics.monthly(d,d).isEmpty());assertEquals(0,statistics.doctors(d,d,0,20).items().stream().filter(x->x.id()==doctorId).findFirst().orElseThrow().appointments());}
    @Test void patientWithoutCompletedVisitAppears(){admin();assertTrue(statistics.patientsWithoutCompleted(0,100).items().stream().anyMatch(x->x.id()==patientId));}
    @Test void periodAndPaginationAreValidated(){admin();assertThrows(IllegalArgumentException.class,()->statistics.summary(LocalDate.of(2030,1,1),LocalDate.of(2031,1,2)));assertThrows(IllegalArgumentException.class,()->statistics.doctors(LocalDate.of(2032,1,1),LocalDate.of(2032,1,2),-1,20));}
    @Test void nonAdminIsDenied(){auth();assertThrows(AccessDeniedException.class,()->statistics.summary(LocalDate.of(2032,1,1),LocalDate.of(2032,1,1)));}
    @Test void monthlyUsesKyivCalendar(){admin();var d=LocalDate.of(2032,1,5);assertTrue(statistics.monthly(d,d).stream().anyMatch(x->x.month().equals(LocalDate.of(2032,1,1))&&x.status().equals("IN_PROGRESS")));}
    @Test void allSixStatusesCountSeparately(){admin();var day=LocalDate.of(2032,1,5);for(var status:com.medicalcenter.enums.AppointmentStatus.values()){jdbc.update("update appointments set status=?, cancellation_reason=? where id=?",status.name(),status.name().equals("CANCELLED")?"тест":null,appointmentId);var counts=statistics.statuses(day,day);assertEquals(1,counts.stream().filter(x->x.status().equals(status.name())).findFirst().orElseThrow().count());assertEquals(1,counts.stream().mapToLong(StatisticsService.StatusCount::count).sum());}}
    @Test void completedValueUsesBookingPriceRatherThanCurrentServicePrice(){admin();jdbc.update("update appointments set status='COMPLETED' where id=?",appointmentId);jdbc.update("update medical_services set price=99 where id=?",serviceId);var d=LocalDate.of(2032,1,5);assertEquals(0,new java.math.BigDecimal("40.00").compareTo(statistics.completedValue(d,d)));assertEquals(1,statistics.services(d,d,0,20).items().stream().filter(x->x.id()==serviceId).findFirst().orElseThrow().completed());}
    @Test void kyivNewYearBoundaryIsHalfOpen(){admin();jdbc.update("update appointments set start_at=?,end_at=? where id=?",java.sql.Timestamp.from(Instant.parse("2031-12-31T22:00:00Z")),java.sql.Timestamp.from(Instant.parse("2031-12-31T22:30:00Z")),appointmentId);assertEquals(0,statistics.summary(LocalDate.of(2031,12,31),LocalDate.of(2031,12,31)).appointments());assertEquals(1,statistics.summary(LocalDate.of(2032,1,1),LocalDate.of(2032,1,1)).appointments());assertEquals(LocalDate.of(2032,1,1),statistics.monthly(LocalDate.of(2032,1,1),LocalDate.of(2032,1,1)).getFirst().month());}
    @Test void inactiveDoctorAndServiceRemainInHistoricalStatistics(){admin();jdbc.update("update appointments set status='COMPLETED' where id=?",appointmentId);jdbc.update("update doctors set is_active=false where id=?",doctorId);jdbc.update("update medical_services set is_active=false where id=?",serviceId);var d=LocalDate.of(2032,1,5);assertEquals(1,statistics.doctors(d,d,0,20).items().stream().filter(x->x.id()==doctorId).findFirst().orElseThrow().completed());assertEquals(1,statistics.services(d,d,0,20).items().stream().filter(x->x.id()==serviceId).findFirst().orElseThrow().completed());}
    @Test void pageHasStableTotalAndNoDuplicateRows(){admin();var d=LocalDate.of(2032,1,5);var first=statistics.doctors(d,d,0,1);var second=statistics.doctors(d,d,1,1);assertEquals(first.total(),second.total());assertTrue(first.items().stream().noneMatch(a->second.items().stream().anyMatch(b->a.id()==b.id())));}
    @Test void deactivatedAdministratorIsDenied(){admin();jdbc.update("update users set is_active=false where id=?",adminId);assertThrows(AccessDeniedException.class,()->statistics.summary(LocalDate.of(2032,1,1),LocalDate.of(2032,1,1)));}
}
