package com.medicalcenter.repository;

import com.medicalcenter.entity.Appointment;
import com.medicalcenter.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;

/** Interval arguments must be ordered and microsecond-aligned; conflict checks do not replace transactional locking or EXCLUDE. */
public interface AppointmentRepository extends JpaRepository<Appointment, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Appointment> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id=:id")
    java.util.Optional<Appointment> lockById(@Param("id") Long id);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByPatient_Id(Long patientId, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByDoctorService_Doctor_Id(Long doctorId, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByDoctorService_MedicalService_Id(Long serviceId, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByStatus(AppointmentStatus status, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByPatient_IdAndStatus(Long patientId, AppointmentStatus status, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByDoctorService_Doctor_IdAndStatus(Long doctorId, AppointmentStatus status, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByStartAtGreaterThanEqualAndStartAtLessThan(Instant from, Instant to, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByDoctorService_Doctor_IdAndStartAtGreaterThanEqualAndStartAtLessThan(Long doctorId, Instant from, Instant to, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByStartAtLessThanAndEndAtGreaterThan(Instant to, Instant from, Pageable pageable);
    @EntityGraph(attributePaths={"patient","doctorService","doctorService.doctor","doctorService.medicalService"})
    Page<Appointment> findByDoctorService_Doctor_IdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(Long doctorId, AppointmentStatus status, Instant from, Instant to, Pageable pageable);

    @Query("select (count(a)>0) from Appointment a where a.doctorService.doctor.id=:doctorId and a.startAt<:requestedEnd and a.endAt>:requestedStart and a.status not in (com.medicalcenter.enums.AppointmentStatus.CANCELLED, com.medicalcenter.enums.AppointmentStatus.NO_SHOW)")
    boolean existsDoctorConflict(@Param("doctorId") Long doctorId,@Param("requestedStart") Instant requestedStart,@Param("requestedEnd") Instant requestedEnd);
    @Query("select (count(a)>0) from Appointment a where a.patient.id=:patientId and a.startAt<:requestedEnd and a.endAt>:requestedStart and a.status not in (com.medicalcenter.enums.AppointmentStatus.CANCELLED, com.medicalcenter.enums.AppointmentStatus.NO_SHOW)")
    boolean existsPatientConflict(@Param("patientId") Long patientId,@Param("requestedStart") Instant requestedStart,@Param("requestedEnd") Instant requestedEnd);
    @Query("select (count(a)>0) from Appointment a where a.doctorService.doctor.id=:doctorId and a.id<>:excludedAppointmentId and a.startAt<:requestedEnd and a.endAt>:requestedStart and a.status not in (com.medicalcenter.enums.AppointmentStatus.CANCELLED, com.medicalcenter.enums.AppointmentStatus.NO_SHOW)")
    boolean existsDoctorConflictExcludingAppointment(@Param("doctorId") Long doctorId,@Param("requestedStart") Instant requestedStart,@Param("requestedEnd") Instant requestedEnd,@Param("excludedAppointmentId") Long excludedAppointmentId);
    @Query("select (count(a)>0) from Appointment a where a.patient.id=:patientId and a.id<>:excludedAppointmentId and a.startAt<:requestedEnd and a.endAt>:requestedStart and a.status not in (com.medicalcenter.enums.AppointmentStatus.CANCELLED, com.medicalcenter.enums.AppointmentStatus.NO_SHOW)")
    boolean existsPatientConflictExcludingAppointment(@Param("patientId") Long patientId,@Param("requestedStart") Instant requestedStart,@Param("requestedEnd") Instant requestedEnd,@Param("excludedAppointmentId") Long excludedAppointmentId);
    boolean existsByDoctorService_Doctor_IdAndStartAtAfterAndStatusIn(Long doctorId, Instant start, java.util.Collection<AppointmentStatus> statuses);
    @Query("select a from Appointment a where a.doctorService.doctor.id=:doctorId and a.startAt<:end and a.endAt>:start and a.status in (com.medicalcenter.enums.AppointmentStatus.SCHEDULED, com.medicalcenter.enums.AppointmentStatus.ARRIVED, com.medicalcenter.enums.AppointmentStatus.IN_PROGRESS, com.medicalcenter.enums.AppointmentStatus.COMPLETED)")
    java.util.List<Appointment> findProtectedForPeriod(@Param("doctorId") Long doctorId, @Param("start") Instant start, @Param("end") Instant end);
    boolean existsByIdAndDoctorService_Doctor_Id(Long id,Long doctorId);
    interface VisitRow {
        Long getAppointmentId(); java.time.Instant getStartAt(); String getDoctorLastName(); String getDoctorFirstName();
        String getServiceName(); com.medicalcenter.enums.AppointmentStatus getStatus(); java.math.BigDecimal getPriceAtBooking(); Boolean getHasMedicalRecord();
    }
    @Query(value="select a.id as appointmentId, a.startAt as startAt, d.lastName as doctorLastName, d.firstName as doctorFirstName, s.name as serviceName, a.status as status, a.priceAtBooking as priceAtBooking, case when exists (select m.id from MedicalRecord m where m.appointment.id=a.id) then true else false end as hasMedicalRecord from Appointment a join a.doctorService ds join ds.doctor d join ds.medicalService s where a.patient.id=:patientId", countQuery="select count(a) from Appointment a where a.patient.id=:patientId")
    Page<VisitRow> visitHistory(@Param("patientId") Long patientId, Pageable pageable);
    boolean existsByPatient_Id(Long patientId);
    boolean existsByDoctorService_Doctor_Id(Long doctorId);
}
