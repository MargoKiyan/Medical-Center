package com.medicalcenter.repository;

import com.medicalcenter.entity.DoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Interval arguments must be valid; editing/self-exclusion and concurrency require service-level coordination. */
public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, Long> {
    List<DoctorSchedule> findByDoctor_IdAndWorkDateOrderByStartTimeAsc(Long doctorId, LocalDate workDate);
    List<DoctorSchedule> findByDoctor_IdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(Long doctorId, LocalDate from, LocalDate to);
    List<DoctorSchedule> findByDoctor_IdAndWorkDateBetweenOrderByWorkDateAscStartTimeAscIdAsc(Long doctorId, LocalDate from, LocalDate to);
    List<DoctorSchedule> findByWorkDateBetweenOrderByWorkDateAscStartTimeAscIdAsc(LocalDate from, LocalDate to);
    @Query("select (count(s) > 0) from DoctorSchedule s where s.doctor.id = :doctorId and s.workDate = :workDate and s.id <> :id and s.startTime < cast(:#{#end.toString()} as LocalTime) and s.endTime > cast(:#{#start.toString()} as LocalTime)")
    boolean overlapsExcluding(@Param("doctorId") Long doctorId, @Param("workDate") LocalDate date, @Param("start") LocalTime start, @Param("end") LocalTime end, @Param("id") Long id);
    @Query("select (count(s) > 0) from DoctorSchedule s where s.doctor.id = :doctorId and s.workDate = :workDate and s.startTime <= cast(:#{#startTime.toString()} as LocalTime) and s.endTime >= cast(:#{#endTime.toString()} as LocalTime)")
    boolean existsByDoctor_IdAndWorkDateAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(@Param("doctorId") Long doctorId, @Param("workDate") LocalDate workDate, @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);
    @Query("select (count(s) > 0) from DoctorSchedule s where s.doctor.id = :doctorId and s.workDate = :workDate and s.startTime < cast(:#{#requestedEnd.toString()} as LocalTime) and s.endTime > cast(:#{#requestedStart.toString()} as LocalTime)")
    boolean existsByDoctor_IdAndWorkDateAndStartTimeLessThanAndEndTimeGreaterThan(@Param("doctorId") Long doctorId, @Param("workDate") LocalDate workDate, @Param("requestedEnd") LocalTime requestedEnd, @Param("requestedStart") LocalTime requestedStart);
}
