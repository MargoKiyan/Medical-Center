-- Medical Center | V2: domain, unique and temporal constraints.
-- btree_gist is a trusted extension; migration account needs CREATE on database.
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE roles
    ADD CONSTRAINT uq_roles_name UNIQUE (name),
    ADD CONSTRAINT chk_roles_name CHECK (name IN ('ADMIN','RECEPTIONIST','DOCTOR'));

ALTER TABLE users
    ADD CONSTRAINT uq_users_username UNIQUE (username),
    ADD CONSTRAINT chk_users_username CHECK (
        username = lower(btrim(username)) AND btrim(username) <> ''),
    ADD CONSTRAINT chk_users_password_hash CHECK (btrim(password_hash) <> '');

ALTER TABLE patients
    ADD CONSTRAINT uq_patients_card_number UNIQUE (card_number),
    ADD CONSTRAINT chk_patients_card_number CHECK (btrim(card_number) <> ''),
    ADD CONSTRAINT chk_patients_last_name CHECK (btrim(last_name) <> ''),
    ADD CONSTRAINT chk_patients_first_name CHECK (btrim(first_name) <> ''),
    ADD CONSTRAINT chk_patients_phone CHECK (btrim(phone) <> ''),
    ADD CONSTRAINT chk_patients_gender CHECK (gender IN ('FEMALE','MALE','OTHER')),
    ADD CONSTRAINT chk_patients_birth_finite CHECK (isfinite(birth_date));

ALTER TABLE specialties
    ADD CONSTRAINT uq_specialties_name UNIQUE (name),
    ADD CONSTRAINT chk_specialties_name CHECK (btrim(name) <> '');

ALTER TABLE doctors
    ADD CONSTRAINT uq_doctors_user UNIQUE (user_id),
    ADD CONSTRAINT chk_doctors_first_name CHECK (btrim(first_name) <> ''),
    ADD CONSTRAINT chk_doctors_last_name CHECK (btrim(last_name) <> ''),
    ADD CONSTRAINT chk_doctors_hire_finite CHECK (isfinite(hire_date));

ALTER TABLE medical_services
    ADD CONSTRAINT uq_medical_services_name UNIQUE (name),
    ADD CONSTRAINT chk_services_name CHECK (btrim(name) <> ''),
    ADD CONSTRAINT chk_services_price CHECK (price BETWEEN 0 AND 99999999.99),
    ADD CONSTRAINT chk_services_duration CHECK (duration_minutes > 0);

ALTER TABLE doctor_schedules
    ADD CONSTRAINT chk_schedules_interval CHECK (
        isfinite(work_date) AND end_time > start_time AND end_time < TIME '24:00:00'),
    ADD CONSTRAINT excl_doctor_schedules_overlap EXCLUDE USING gist (
        doctor_id WITH =,
        tsrange(work_date + start_time, work_date + end_time, '[)') WITH &&
    );

ALTER TABLE appointments
    ADD CONSTRAINT chk_appointments_interval CHECK (
        isfinite(start_at) AND isfinite(end_at) AND end_at > start_at),
    ADD CONSTRAINT chk_appointments_price CHECK (price_at_booking BETWEEN 0 AND 99999999.99),
    ADD CONSTRAINT chk_appointments_status CHECK (status IN (
        'SCHEDULED','ARRIVED','IN_PROGRESS','COMPLETED','CANCELLED','NO_SHOW')),
    ADD CONSTRAINT chk_appointments_cancellation CHECK (
        (status = 'CANCELLED' AND cancellation_reason IS NOT NULL AND btrim(cancellation_reason) <> '')
        OR (status <> 'CANCELLED' AND cancellation_reason IS NULL)),
    ADD CONSTRAINT chk_appointments_updated CHECK (updated_at >= created_at),
    ADD CONSTRAINT excl_appointments_doctor_overlap EXCLUDE USING gist (
        doctor_id WITH =, tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status NOT IN ('CANCELLED','NO_SHOW')),
    ADD CONSTRAINT excl_appointments_patient_overlap EXCLUDE USING gist (
        patient_id WITH =, tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status NOT IN ('CANCELLED','NO_SHOW'));

ALTER TABLE medical_records
    ADD CONSTRAINT uq_medical_records_appointment UNIQUE (appointment_id),
    ADD CONSTRAINT chk_medical_records_examination CHECK (btrim(examination_results) <> ''),
    ADD CONSTRAINT chk_medical_records_updated CHECK (updated_at >= created_at);

-- Cross-table rules intentionally remain in the Spring service layer:
-- active entities, doctor account role, schedule containment, status transitions,
-- ownership, completion + medical record atomicity, updated_at on updates.
-- No volatile CURRENT_DATE checks: validate age and booking dates in services.
