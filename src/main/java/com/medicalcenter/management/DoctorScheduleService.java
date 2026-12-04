package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.*;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.validation.SecondPrecision;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotNull;
import java.time.*;
import java.time.zone.ZoneOffsetTransition;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST') or @currentUserService.hasRole('DOCTOR')")
public class DoctorScheduleService {
    public static final ZoneId CLINIC_ZONE = ZoneId.of("Europe/Kyiv");
    public record Input(@NotNull Long doctorId, @NotNull LocalDate workDate, @NotNull @SecondPrecision LocalTime startTime, @NotNull @SecondPrecision LocalTime endTime) {}
    public record Info(Long id, Long doctorId, LocalDate workDate, LocalTime startTime, LocalTime endTime) {}
    public record DoctorChoice(Long id, String label) {}
    private final DoctorScheduleRepository schedules; private final DoctorRepository doctors; private final AppointmentRepository appointments;
    private final CurrentUserService current; private final ManagementSupport support; private final EntityManager em;
    public DoctorScheduleService(DoctorScheduleRepository schedules, DoctorRepository doctors, AppointmentRepository appointments, CurrentUserService current, ManagementSupport support, EntityManager em) {
        this.schedules=schedules; this.doctors=doctors; this.appointments=appointments; this.current=current; this.support=support; this.em=em;
    }
    private Info info(DoctorSchedule s) { return new Info(s.getId(),s.getDoctor().getId(),s.getWorkDate(),s.getStartTime(),s.getEndTime()); }
    private Long allowedDoctor(Long requested) {
        var user=current.requireCurrent();
        if(user.role()==UserRole.DOCTOR) {
            if(user.doctorId()==null || (requested!=null && !requested.equals(user.doctorId()))) throw new AccessDeniedException("Доступ заборонено");
            return user.doctorId();
        }
        return requested;
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST')")
    @Transactional(readOnly=true) public org.springframework.data.domain.Page<DoctorChoice> doctors(String filter, int page, int size) {
        return doctors.findAll((root,q,cb)->filter==null || filter.isBlank()?cb.conjunction():cb.or(
                cb.like(cb.lower(root.get("lastName")),ManagementSupport.like(filter),'\\'),
                cb.like(cb.lower(root.get("firstName")),ManagementSupport.like(filter),'\\')),
                support.page(page,size,"lastName",false,Set.of("lastName"))).map(d -> new DoctorChoice(d.getId(),d.getLastName()+" "+d.getFirstName()));
    }
    @Transactional(readOnly=true) public List<Info> list(Long doctorId, LocalDate from, LocalDate to) {
        if(from==null || to==null || from.isAfter(to) || java.time.temporal.ChronoUnit.DAYS.between(from,to)>30) throw new IllegalArgumentException("Період має становити не більше 31 дня");
        Long id=allowedDoctor(doctorId);
        var rows=id==null?schedules.findByWorkDateBetweenOrderByWorkDateAscStartTimeAscIdAsc(from,to):schedules.findByDoctor_IdAndWorkDateBetweenOrderByWorkDateAscStartTimeAscIdAsc(id,from,to);
        return rows.stream().map(this::info).toList();
    }
    @Transactional(readOnly=true) public Info get(Long id) {
        var s=schedules.findById(id).orElseThrow(ManagementException::missing); allowedDoctor(s.getDoctor().getId()); return info(s);
    }
    @Transactional(readOnly=true) public boolean contains(Long doctorId, LocalDate date, LocalTime start, LocalTime end) {
        allowedDoctor(doctorId); validateInterval(new Input(doctorId,date,start,end));
        return schedules.existsByDoctor_IdAndWorkDateAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(doctorId,date,start,end);
    }
    @Transactional(readOnly=true) public boolean overlaps(Long doctorId, LocalDate date, LocalTime start, LocalTime end) {
        allowedDoctor(doctorId); validateInterval(new Input(doctorId,date,start,end));
        return schedules.existsByDoctor_IdAndWorkDateAndStartTimeLessThanAndEndTimeGreaterThan(doctorId,date,end,start);
    }
    private void validateInterval(Input i) {
        support.validate(i);
        if(!i.startTime().isBefore(i.endTime())) throw new IllegalArgumentException("Початок має бути раніше завершення");
        toRange(i.workDate(),i.startTime(),i.endTime());
    }
    /** Reject gaps, overlaps and any offset transition within the interval. */
    static Instant[] toRange(LocalDate date, LocalTime start, LocalTime end) {
        var rules=CLINIC_ZONE.getRules(); var a=date.atTime(start); var b=date.atTime(end);
        if(rules.getValidOffsets(a).size()!=1 || rules.getValidOffsets(b).size()!=1) throw new IllegalArgumentException("Неоднозначний або неіснуючий час у Києві");
        Instant first=a.toInstant(rules.getValidOffsets(a).getFirst()), last=b.toInstant(rules.getValidOffsets(b).getFirst());
        ZoneOffsetTransition transition=rules.nextTransition(first.minusNanos(1));
        if(transition!=null && !transition.getInstant().isAfter(last)) throw new IllegalArgumentException("Інтервал перетинає перехід часу в Києві");
        return new Instant[]{first,last};
    }
    private void noOverlap(Input i, Long exclude) {
        boolean overlap=exclude==null?schedules.existsByDoctor_IdAndWorkDateAndStartTimeLessThanAndEndTimeGreaterThan(i.doctorId(),i.workDate(),i.endTime(),i.startTime()):schedules.overlapsExcluding(i.doctorId(),i.workDate(),i.startTime(),i.endTime(),exclude);
        if(overlap) throw ManagementException.conflict("Робочі інтервали перетинаються");
    }
    private void protectAppointments(Long doctorId, Set<LocalDate> dates, Long replacedId, Input replacement) {
        for(LocalDate date:dates) {
            var ranges=new ArrayList<Instant[]>();
            for(var s:schedules.findByDoctor_IdAndWorkDateOrderByStartTimeAsc(doctorId,date)) if(!s.getId().equals(replacedId)) {
                try { ranges.add(toRange(date,s.getStartTime(),s.getEndTime())); } catch(IllegalArgumentException ex) { /* Legacy ambiguous interval cannot establish safe coverage. */ }
            }
            if(replacement!=null && replacement.workDate().equals(date)) ranges.add(toRange(date,replacement.startTime(),replacement.endTime()));
            Instant start=date.atStartOfDay(CLINIC_ZONE).toInstant(), end=date.plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();
            for(var a:appointments.findProtectedForPeriod(doctorId,start,end)) {
                boolean covered=ranges.stream().anyMatch(r->!a.getStartAt().isBefore(r[0]) && !a.getEndAt().isAfter(r[1]));
                if(!covered) throw ManagementException.conflict("Зміна порушить графік наявного прийому");
            }
        }
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info create(Input i) {
        validateInterval(i); var doctor=doctors.lockById(i.doctorId()).orElseThrow(ManagementException::missing);
        if(!doctor.getActive()) throw ManagementException.conflict("Лікар неактивний");
        noOverlap(i,null);
        try{return info(schedules.saveAndFlush(new DoctorSchedule(doctor,i.workDate(),i.startTime(),i.endTime())));}catch(DataIntegrityViolationException ex){throw conflict(ex);}
    }
    private DoctorSchedule lockSchedule(Long id) {
        var existing=schedules.findById(id).orElseThrow(ManagementException::missing);
        doctors.lockById(existing.getDoctor().getId()).orElseThrow(ManagementException::missing);
        try { em.refresh(existing); } catch(jakarta.persistence.EntityNotFoundException e) { throw ManagementException.missing(); }
        return existing;
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info update(Long id, Input i) {
        validateInterval(i); var s=lockSchedule(id);
        if(!s.getDoctor().getId().equals(i.doctorId())) throw new IllegalArgumentException("Лікаря інтервалу змінювати не можна");
        noOverlap(i,id); var dates=new HashSet<LocalDate>(); dates.add(s.getWorkDate()); dates.add(i.workDate()); protectAppointments(i.doctorId(),dates,id,i);
        s.setWorkDate(i.workDate());s.setStartTime(i.startTime());s.setEndTime(i.endTime());
        try{schedules.flush();return info(s);}catch(DataIntegrityViolationException ex){throw conflict(ex);}
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public void delete(Long id) {
        var s=lockSchedule(id);protectAppointments(s.getDoctor().getId(),Set.of(s.getWorkDate()),id,null);schedules.delete(s);schedules.flush();
    }
    private RuntimeException conflict(DataIntegrityViolationException e) {
        for(Throwable t=e;t!=null;t=t.getCause()) if(t instanceof org.hibernate.exception.ConstraintViolationException c && "23P01".equals(c.getSQLState())) return ManagementException.conflict("Робочі інтервали перетинаються");
        return e;
    }
}
