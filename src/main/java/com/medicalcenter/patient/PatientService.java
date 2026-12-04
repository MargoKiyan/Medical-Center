package com.medicalcenter.patient;

import com.medicalcenter.entity.Patient;
import com.medicalcenter.repository.PatientRepository;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST')")
public class PatientService {
    private static final Set<String> SORT_FIELDS = Set.of("id", "cardNumber", "lastName", "firstName", "birthDate", "phone", "active", "createdAt");
    private final PatientRepository patients;
    private final Validator validator;
    public PatientService(PatientRepository patients, Validator validator) { this.patients = patients; this.validator = validator; }
    private void validate(PatientInput input) {
        if (input == null) throw new IllegalArgumentException("Потрібні дані пацієнта");
        var violations = validator.validate(input);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
    }
    private void copy(Patient p, PatientInput d) {
        p.setCardNumber(d.cardNumber()); p.setLastName(d.lastName()); p.setFirstName(d.firstName());
        p.setMiddleName(d.middleName()); p.setBirthDate(d.birthDate()); p.setGender(d.gender());
        p.setPhone(d.phone()); p.setEmail(d.email()); p.setAddress(d.address());
    }
    private PatientResponse save(Patient patient) {
        try { return PatientResponse.from(patients.saveAndFlush(patient)); }
        catch (DataIntegrityViolationException ex) {
            for (Throwable cause=ex; cause!=null; cause=cause.getCause()) {
                if (cause instanceof org.hibernate.exception.ConstraintViolationException violation
                        && "uq_patients_card_number".equals(violation.getConstraintName())) throw new DuplicateCardException();
            }
            throw ex;
        }
    }
    @Transactional public PatientResponse register(PatientInput input) {
        validate(input); var patient = new Patient(input.cardNumber(), input.lastName(), input.firstName(), input.birthDate(), input.phone());
        copy(patient, input); return save(patient);
    }
    @Transactional public PatientResponse update(Long id, PatientInput input) {
        validate(input); var patient = patients.lockById(id).orElseThrow(PatientNotFoundException::new);
        copy(patient, input); return save(patient);
    }
    @Transactional public PatientResponse archive(Long id) { var p=patients.lockById(id).orElseThrow(PatientNotFoundException::new); p.setActive(false); return save(p); }
    @Transactional public PatientResponse restore(Long id) { var p=patients.lockById(id).orElseThrow(PatientNotFoundException::new); p.setActive(true); return save(p); }
    @Transactional(readOnly=true) public PatientResponse get(Long id) { return PatientResponse.from(patients.findById(id).orElseThrow(PatientNotFoundException::new)); }
    @Transactional(readOnly=true) public PatientResponse byCard(String card) { return PatientResponse.from(patients.findByCardNumber(card).orElseThrow(PatientNotFoundException::new)); }
    @Transactional(readOnly=true) public Page<PatientResponse> search(String card, String lastName, Boolean active, int page, int size, String sort, boolean descending) {
        if (page < 0 || size < 1 || size > 100 || !SORT_FIELDS.contains(sort)) throw new IllegalArgumentException("Неприпустимі параметри сторінки або сортування");
        Sort order = Sort.by(descending ? Sort.Direction.DESC : Sort.Direction.ASC, sort);
        if (!"id".equals(sort)) order = order.and(Sort.by("id"));
        Specification<Patient> spec = (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (active != null) predicates.add(cb.equal(root.get("active"), active));
            if (card != null && !card.isBlank()) predicates.add(cb.equal(root.get("cardNumber"), card.strip()));
            if (lastName != null && !lastName.isBlank()) {
                String value = lastName.strip().toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                predicates.add(cb.like(cb.lower(root.get("lastName")), "%" + value + "%", '\\'));
            }
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return patients.findAll(spec, PageRequest.of(page,size,order)).map(PatientResponse::from);
    }
}
