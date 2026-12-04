package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.*;
import com.medicalcenter.repository.*;
import com.medicalcenter.security.CurrentUserService;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST') or @currentUserService.hasRole('DOCTOR')")
public class AppointmentService {
    private static final ZoneId ZONE=DoctorScheduleService.CLINIC_ZONE;
    private static final String STAFF="@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST')";
    public record Create(@NotNull Long patientId,@NotNull Long doctorId,@NotNull Long serviceId,@NotNull LocalDateTime start,String notes) {}
    public record Reschedule(@NotNull LocalDateTime start) {}
    public record Cancel(@NotBlank String reason) {}
    public record Info(Long id,Long patientId,String patientName,String cardNumber,Long doctorId,String doctorName,Long serviceId,String serviceName,
                       Instant startAt,Instant endAt,LocalDateTime localStart,LocalDateTime localEnd,BigDecimal priceAtBooking,AppointmentStatus status,String notes,String cancellationReason) {}
    public record Availability(BigDecimal price,int durationMinutes,List<LocalDateTime> slots) {}
    public record ServiceChoice(Long id,String name,BigDecimal price,int durationMinutes) {}
    private record Locked(Doctor doctor,Patient patient,MedicalService service,DoctorService link) {}
    private final AppointmentRepository appointments;private final DoctorRepository doctors;private final PatientRepository patients;private final MedicalServiceRepository services;
    private final DoctorServiceRepository links;private final DoctorScheduleRepository schedules;private final UserRepository users;
    private final CurrentUserService current;private final ManagementSupport support;private final EntityManager em;
    public AppointmentService(AppointmentRepository appointments,DoctorRepository doctors,PatientRepository patients,MedicalServiceRepository services,DoctorServiceRepository links,DoctorScheduleRepository schedules,UserRepository users,CurrentUserService current,ManagementSupport support,EntityManager em) {
        this.appointments=appointments;this.doctors=doctors;this.patients=patients;this.services=services;this.links=links;this.schedules=schedules;this.users=users;this.current=current;this.support=support;this.em=em;
    }
    private Info info(Appointment a) {
        var p=a.getPatient();var d=a.getDoctorService().getDoctor();var s=a.getDoctorService().getMedicalService();
        return new Info(a.getId(),p.getId(),p.getLastName()+" "+p.getFirstName(),p.getCardNumber(),d.getId(),d.getLastName()+" "+d.getFirstName(),s.getId(),s.getName(),a.getStartAt(),a.getEndAt(),LocalDateTime.ofInstant(a.getStartAt(),ZONE),LocalDateTime.ofInstant(a.getEndAt(),ZONE),a.getPriceAtBooking(),a.getStatus(),a.getNotes(),a.getCancellationReason());
    }
    private Long allowedDoctor(Long requested) {
        var u=current.requireCurrent();if(u.role()!=UserRole.DOCTOR)return requested;
        if(u.doctorId()==null || (requested!=null&&!requested.equals(u.doctorId())))throw new AccessDeniedException("Доступ заборонено");return u.doctorId();
    }
    @Transactional(readOnly=true) public Info get(Long id) {var a=appointments.findById(id).orElseThrow(ManagementException::missing);allowedDoctor(a.getDoctorService().getDoctor().getId());return info(a);}
    @Transactional(readOnly=true) public Page<Info> search(Long doctorId,Long patientId,Long serviceId,AppointmentStatus status,Instant from,Instant to,int page,int size,String sort,boolean descending) {
        var owner=allowedDoctor(doctorId);if(from!=null&&to!=null&&!from.isBefore(to))throw new IllegalArgumentException("Некоректний період");
        return appointments.findAll((root,q,cb)->{
            var terms=new ArrayList<jakarta.persistence.criteria.Predicate>();
            if(owner!=null)terms.add(cb.equal(root.get("doctorService").get("doctor").get("id"),owner));
            if(patientId!=null)terms.add(cb.equal(root.get("patient").get("id"),patientId));
            if(serviceId!=null)terms.add(cb.equal(root.get("doctorService").get("medicalService").get("id"),serviceId));
            if(status!=null)terms.add(cb.equal(root.get("status"),status));
            if(from!=null)terms.add(cb.greaterThanOrEqualTo(root.get("startAt"),from));
            if(to!=null)terms.add(cb.lessThan(root.get("startAt"),to));return cb.and(terms.toArray(jakarta.persistence.criteria.Predicate[]::new));
        },support.page(page,size,sort,descending,Set.of("id","startAt","endAt","status","createdAt"))).map(this::info);
    }
    private Locked lock(Long doctorId,Long patientId,Long serviceId) {
        var d=doctors.lockById(doctorId).orElseThrow(ManagementException::missing);em.refresh(d);
        var p=patients.lockById(patientId).orElseThrow(ManagementException::missing);em.refresh(p);
        var s=services.lockById(serviceId).orElseThrow(ManagementException::missing);em.refresh(s);
        var link=links.findById(new DoctorServiceId(doctorId,serviceId)).orElseThrow(()->ManagementException.conflict("Послугу не призначено лікарю"));em.refresh(link);
        return new Locked(d,p,s,link);
    }
    private void active(Locked l) {
        if(!l.doctor().getActive()||!l.patient().getActive()||!l.service().getActive()||!l.link().getActive())throw ManagementException.conflict("Лікар, пацієнт або послуга неактивні");
    }
    static Instant[] range(LocalDateTime start,Duration duration) {
        if(start==null||start.getNano()%1000!=0 || duration.isNegative() || duration.isZero())throw new IllegalArgumentException("Некоректна точність або тривалість");
        var offsets=ZONE.getRules().getValidOffsets(start);if(offsets.size()!=1)throw new IllegalArgumentException("Неоднозначний або неіснуючий час");
        Instant first=start.toInstant(offsets.getFirst()),last=first.plus(duration);var end=LocalDateTime.ofInstant(last,ZONE);
        if(!start.toLocalDate().equals(end.toLocalDate()) || !start.toLocalTime().isBefore(end.toLocalTime()))throw ManagementException.conflict("Прийом має належати одному робочому дню");
        Instant[] verified=DoctorScheduleService.toRange(start.toLocalDate(),start.toLocalTime(),end.toLocalTime());
        if(!verified[0].equals(first)||!verified[1].equals(last))throw new IllegalArgumentException("Перехід часового поясу");
        return new Instant[]{first,last};
    }
    private void validateBooking(Locked l,LocalDateTime start,Duration duration,Long exclude) {
        active(l);var r=range(start,duration);if(!r[0].isAfter(Instant.now()))throw ManagementException.conflict("Не можна записати на минулий час");
        LocalDateTime end=LocalDateTime.ofInstant(r[1],ZONE);
        boolean covered=schedules.findByDoctor_IdAndWorkDateOrderByStartTimeAsc(l.doctor().getId(),start.toLocalDate()).stream().anyMatch(s->!start.toLocalTime().isBefore(s.getStartTime())&&!end.toLocalTime().isAfter(s.getEndTime()));
        if(!covered)throw ManagementException.conflict("Прийом має повністю належати одному робочому інтервалу");
        boolean dc=exclude==null?appointments.existsDoctorConflict(l.doctor().getId(),r[0],r[1]):appointments.existsDoctorConflictExcludingAppointment(l.doctor().getId(),r[0],r[1],exclude);
        boolean pc=exclude==null?appointments.existsPatientConflict(l.patient().getId(),r[0],r[1]):appointments.existsPatientConflictExcludingAppointment(l.patient().getId(),r[0],r[1],exclude);
        if(dc||pc)throw ManagementException.conflict("Час лікаря або пацієнта вже зайнятий");
    }
    private Info flush(Appointment a) {try{return info(appointments.saveAndFlush(a));}catch(DataIntegrityViolationException ex){for(Throwable t=ex;t!=null;t=t.getCause())if(t instanceof org.hibernate.exception.ConstraintViolationException c && ("23P01".equals(c.getSQLState())||"23503".equals(c.getSQLState())))throw ManagementException.conflict("Конфлікт запису на прийом");throw ex;}}
    @PreAuthorize(STAFF) @Transactional public Info create(Create input) {
        support.validate(input);var l=lock(input.doctorId(),input.patientId(),input.serviceId());var duration=Duration.ofMinutes(l.service().getDurationMinutes());validateBooking(l,input.start(),duration,null);var r=range(input.start(),duration);
        var creator=users.findById(current.requireCurrent().id()).orElseThrow(ManagementException::missing);var a=new Appointment(l.patient(),l.link(),creator,r[0],r[1],l.service().getPrice());a.setNotes(input.notes());return flush(a);
    }
    Appointment lockedAppointment(Long id) {
        var initial=appointments.findById(id).orElseThrow(ManagementException::missing);Long d=initial.getDoctorService().getDoctor().getId(),p=initial.getPatient().getId(),s=initial.getDoctorService().getMedicalService().getId();
        lock(d,p,s);var a=appointments.lockById(id).orElseThrow(ManagementException::missing);em.refresh(a);return a;
    }
    @PreAuthorize(STAFF) @Transactional public Info reschedule(Long id,Reschedule input) {
        support.validate(input);var a=lockedAppointment(id);if(a.getStatus()!=AppointmentStatus.SCHEDULED)throw ManagementException.conflict("Переносити можна лише запланований прийом");
        var l=new Locked(a.getDoctorService().getDoctor(),a.getPatient(),a.getDoctorService().getMedicalService(),a.getDoctorService());var duration=Duration.between(a.getStartAt(),a.getEndAt());validateBooking(l,input.start(),duration,id);var r=range(input.start(),duration);a.setStartAt(r[0]);a.setEndAt(r[1]);return flush(a);
    }
    @PreAuthorize(STAFF) @Transactional public Info cancel(Long id,Cancel input) {support.validate(input);var a=lockedAppointment(id);if(a.getStatus()!=AppointmentStatus.SCHEDULED&&a.getStatus()!=AppointmentStatus.ARRIVED)throw ManagementException.conflict("Цей прийом не можна скасувати");a.setStatus(AppointmentStatus.CANCELLED);a.setCancellationReason(input.reason().strip());return flush(a);}
    @PreAuthorize(STAFF) @Transactional public Info arrive(Long id) {var a=lockedAppointment(id);if(a.getStatus()!=AppointmentStatus.SCHEDULED)throw ManagementException.conflict("Прибуття можливе лише для запланованого прийому");a.setStatus(AppointmentStatus.ARRIVED);return flush(a);}
    @PreAuthorize(STAFF) @Transactional public Info noShow(Long id) {var a=lockedAppointment(id);if(a.getStatus()!=AppointmentStatus.SCHEDULED||Instant.now().isBefore(a.getEndAt()))throw ManagementException.conflict("Неявку можна позначити після закінчення запланованого прийому");a.setStatus(AppointmentStatus.NO_SHOW);return flush(a);}
    @PreAuthorize("@currentUserService.hasRole('DOCTOR')") @Transactional public Info start(Long id) {var a=lockedAppointment(id);allowedDoctor(a.getDoctorService().getDoctor().getId());if(a.getStatus()!=AppointmentStatus.ARRIVED)throw ManagementException.conflict("Почати можна лише прийом з прибулим пацієнтом");a.setStatus(AppointmentStatus.IN_PROGRESS);return flush(a);}
    @PreAuthorize(STAFF) @Transactional(readOnly=true) public List<ServiceChoice> availableServices(Long doctorId) {
        if(doctorId==null)throw new IllegalArgumentException("Оберіть лікаря");
        return links.findByDoctor_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(doctorId).stream().map(l->{var s=l.getMedicalService();return new ServiceChoice(s.getId(),s.getName(),s.getPrice(),s.getDurationMinutes());}).sorted(Comparator.comparing(ServiceChoice::name).thenComparing(ServiceChoice::id)).toList();
    }
    @PreAuthorize(STAFF) @Transactional(readOnly=true) public Availability availability(Long doctorId,Long serviceId,Long patientId,LocalDate date) {
        if(doctorId==null||serviceId==null||patientId==null||date==null)throw new IllegalArgumentException("Потрібні всі параметри");
        var d=doctors.findById(doctorId).orElseThrow(ManagementException::missing);var p=patients.findById(patientId).orElseThrow(ManagementException::missing);var s=services.findById(serviceId).orElseThrow(ManagementException::missing);
        var l=new Locked(d,p,s,links.findById(new DoctorServiceId(doctorId,serviceId)).orElseThrow(()->ManagementException.conflict("Послугу не призначено лікарю")));active(l);
        return availableSlots(l,date,Duration.ofMinutes(s.getDurationMinutes()),null,s.getPrice());
    }
    @PreAuthorize(STAFF) @Transactional(readOnly=true) public Availability rescheduleAvailability(Long id,LocalDate date) {
        if(date==null)throw new IllegalArgumentException("Оберіть дату");
        var a=appointments.findById(id).orElseThrow(ManagementException::missing);
        if(a.getStatus()!=AppointmentStatus.SCHEDULED)throw ManagementException.conflict("Переносити можна лише запланований прийом");
        var link=a.getDoctorService();var l=new Locked(link.getDoctor(),a.getPatient(),link.getMedicalService(),link);active(l);
        return availableSlots(l,date,Duration.between(a.getStartAt(),a.getEndAt()),id,a.getPriceAtBooking());
    }
    private Availability availableSlots(Locked l,LocalDate date,Duration duration,Long exclude,BigDecimal price) {
        var slots=new ArrayList<LocalDateTime>();
        for(var schedule:schedules.findByDoctor_IdAndWorkDateOrderByStartTimeAsc(l.doctor().getId(),date)) {
            var t=date.atTime(schedule.getStartTime()).withSecond(0).withNano(0);int remainder=t.getMinute()%15;if(remainder!=0)t=t.plusMinutes(15-remainder);if(t.toLocalTime().isBefore(schedule.getStartTime()))t=t.plusMinutes(15);
            while(t.toLocalDate().equals(date)&&t.toLocalTime().isBefore(schedule.getEndTime())) {try{validateBooking(l,t,duration,exclude);slots.add(t);}catch(ManagementException|IllegalArgumentException ex){}t=t.plusMinutes(15);}
        }
        return new Availability(price,Math.toIntExact(duration.toMinutes()),List.copyOf(slots));
    }
}
