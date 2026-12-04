package com.medicalcenter.management;

import com.medicalcenter.enums.AppointmentStatus;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN')")
@Transactional(readOnly = true)
public class StatisticsService {
    private static final ZoneId ZONE = ZoneId.of("Europe/Kyiv");
    private final NamedParameterJdbcTemplate jdbc;
    public StatisticsService(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Summary(long patients, long activePatients, long activeDoctors, long activeServices, long appointments, long completed, long cancelled, long noShows, BigDecimal completedValue) {}
    public record StatusCount(String status, long count) {}
    public record DoctorCount(long id, String name, long appointments, long completed) {}
    public record ServiceCount(long id, String name, long completed) {}
    public record MonthCount(LocalDate month, String status, long count) {}
    public record PatientRow(long id, String cardNumber, String lastName, String firstName) {}
    public record ResultPage<T>(List<T> items, long total, int page, int size) {}
    public record Range(LocalDate from, LocalDate to) {
        public Range { if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from,to) >= 366) throw new IllegalArgumentException("Некоректний період"); }
        MapSqlParameterSource params() { return new MapSqlParameterSource().addValue("from",Timestamp.from(from.atStartOfDay(ZONE).toInstant())).addValue("to",Timestamp.from(to.plusDays(1).atStartOfDay(ZONE).toInstant())); }
    }
    public Summary summary(LocalDate from, LocalDate to) {
        var p = new Range(from,to).params();
        return jdbc.queryForObject("""
            SELECT (SELECT count(*) FROM patients) patients,
              (SELECT count(*) FROM patients WHERE is_active) active_patients,
              (SELECT count(*) FROM doctors WHERE is_active) active_doctors,
              (SELECT count(*) FROM medical_services WHERE is_active) active_services,
              count(*) appointments, count(*) FILTER (WHERE status='COMPLETED') completed,
              count(*) FILTER (WHERE status='CANCELLED') cancelled,
              count(*) FILTER (WHERE status='NO_SHOW') no_shows,
              coalesce(sum(price_at_booking) FILTER (WHERE status='COMPLETED'),0) value
            FROM appointments WHERE start_at >= :from AND start_at < :to
            """,p,(rs,n)->new Summary(rs.getLong("patients"),rs.getLong("active_patients"),rs.getLong("active_doctors"),rs.getLong("active_services"),rs.getLong("appointments"),rs.getLong("completed"),rs.getLong("cancelled"),rs.getLong("no_shows"),rs.getBigDecimal("value")));
    }
    public List<StatusCount> statuses(LocalDate from,LocalDate to) {
        var values=jdbc.query("SELECT status,count(*) n FROM appointments WHERE start_at>=:from AND start_at<:to GROUP BY status",new Range(from,to).params(),(rs,n)->new StatusCount(rs.getString(1),rs.getLong(2)));
        var map=new HashMap<String,Long>(); values.forEach(v->map.put(v.status(),v.count()));
        return Arrays.stream(AppointmentStatus.values()).map(s->new StatusCount(s.name(),map.getOrDefault(s.name(),0L))).toList();
    }
    private MapSqlParameterSource page(LocalDate from,LocalDate to,int page,int size) {
        if(page<0||size<1||size>100|| (long)page*size>Integer.MAX_VALUE) throw new IllegalArgumentException("Некоректна пагінація");
        return new Range(from,to).params().addValue("limit",size).addValue("offset",page*size);
    }
    public ResultPage<DoctorCount> doctors(LocalDate from,LocalDate to,int page,int size) {
        var p=page(from,to,page,size); var total=jdbc.queryForObject("SELECT count(*) FROM doctors",p,Long.class);
        var rows=jdbc.query("""
          SELECT d.id,d.last_name,d.first_name,count(a.id) n,count(a.id) FILTER(WHERE a.status='COMPLETED') completed
          FROM doctors d LEFT JOIN appointments a ON a.doctor_id=d.id AND a.start_at>=:from AND a.start_at<:to
          GROUP BY d.id ORDER BY n DESC,d.last_name,d.first_name,d.id LIMIT :limit OFFSET :offset
          """,p,(r,n)->new DoctorCount(r.getLong("id"),r.getString("last_name")+" "+r.getString("first_name"),r.getLong("n"),r.getLong("completed")));
        return new ResultPage<>(rows,total,page,size);
    }
    public ResultPage<ServiceCount> services(LocalDate from,LocalDate to,int page,int size) {
        var p=page(from,to,page,size);var total=jdbc.queryForObject("SELECT count(*) FROM medical_services",p,Long.class);
        var rows=jdbc.query("""
          SELECT s.id,s.name,count(a.id) n FROM medical_services s LEFT JOIN appointments a
          ON a.service_id=s.id AND a.status='COMPLETED' AND a.start_at>=:from AND a.start_at<:to
          GROUP BY s.id ORDER BY n DESC,s.name,s.id LIMIT :limit OFFSET :offset
          """,p,(r,n)->new ServiceCount(r.getLong("id"),r.getString("name"),r.getLong("n")));
        return new ResultPage<>(rows,total,page,size);
    }
    public BigDecimal completedValue(LocalDate from,LocalDate to) {return summary(from,to).completedValue();}
    public List<MonthCount> monthly(LocalDate from,LocalDate to) {
        return jdbc.query("""
          SELECT date_trunc('month',start_at AT TIME ZONE 'Europe/Kyiv')::date AS month_start,status,count(*) n
          FROM appointments WHERE start_at>=:from AND start_at<:to GROUP BY 1,2 ORDER BY 1,2
          """,new Range(from,to).params(),(r,n)->new MonthCount(r.getDate("month_start").toLocalDate(),r.getString("status"),r.getLong("n")));
    }
    public ResultPage<PatientRow> patientsWithoutCompleted(int page,int size) {
        if(page<0||size<1||size>100||(long)page*size>Integer.MAX_VALUE)throw new IllegalArgumentException("Некоректна пагінація");
        var p=new MapSqlParameterSource().addValue("limit",size).addValue("offset",page*size);
        String where=" FROM patients p WHERE NOT EXISTS (SELECT 1 FROM appointments a WHERE a.patient_id=p.id AND a.status='COMPLETED')";
        long total=jdbc.queryForObject("SELECT count(*)"+where,p,Long.class);
        var rows=jdbc.query("SELECT p.id,p.card_number,p.last_name,p.first_name"+where+" ORDER BY p.last_name,p.first_name,p.id LIMIT :limit OFFSET :offset",p,(r,n)->new PatientRow(r.getLong(1),r.getString(2),r.getString(3),r.getString(4)));
        return new ResultPage<>(rows,total,page,size);
    }
}
