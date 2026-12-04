-- Medical Center | V3: initial B-tree indexes for queries and foreign keys.
-- PK, UNIQUE and EXCLUDE constraints already create their own indexes.
CREATE INDEX idx_users_role ON users(role_id);
CREATE INDEX idx_patients_name ON patients(last_name, first_name);
CREATE INDEX idx_doctors_specialty ON doctors(specialty_id);
CREATE INDEX idx_doctor_services_service ON doctor_services(service_id);
CREATE INDEX idx_schedules_doctor_date ON doctor_schedules(doctor_id, work_date);
CREATE INDEX idx_appointments_doctor_start ON appointments(doctor_id, start_at);
CREATE INDEX idx_appointments_patient_start ON appointments(patient_id, start_at);
CREATE INDEX idx_appointments_start ON appointments(start_at);
CREATE INDEX idx_appointments_doctor_service ON appointments(doctor_id, service_id);
CREATE INDEX idx_appointments_creator ON appointments(created_by);
-- Measure with EXPLAIN (ANALYZE, BUFFERS) on representative data.
-- B-tree name index is for ordering/equality; not a guarantee of ILIKE '%...%' speed.
