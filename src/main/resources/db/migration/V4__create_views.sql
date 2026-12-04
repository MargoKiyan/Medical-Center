-- Medical Center | V4: read-only projections for UI/reporting.
-- These views are not an authorization boundary. Do not expose directly to clients.
CREATE VIEW v_appointment_schedule AS
SELECT a.id AS appointment_id, a.patient_id, p.card_number,
       p.last_name AS patient_last_name, p.first_name AS patient_first_name,
       a.doctor_id, d.last_name AS doctor_last_name, d.first_name AS doctor_first_name,
       a.service_id, s.name AS service_name, a.start_at, a.end_at,
       a.price_at_booking, a.status
FROM appointments a
JOIN patients p ON p.id = a.patient_id
JOIN doctors d ON d.id = a.doctor_id
JOIN medical_services s ON s.id = a.service_id;

-- Administrative visit history without clinical text.
CREATE VIEW v_patient_visit_history AS
SELECT a.id AS appointment_id, a.patient_id, a.doctor_id,
       d.last_name AS doctor_last_name, d.first_name AS doctor_first_name,
       a.service_id, s.name AS service_name, a.start_at, a.end_at,
       a.price_at_booking, (mr.id IS NOT NULL) AS has_medical_record
FROM appointments a
JOIN doctors d ON d.id = a.doctor_id
JOIN medical_services s ON s.id = a.service_id
LEFT JOIN medical_records mr ON mr.appointment_id = a.id
WHERE a.status = 'COMPLETED';

CREATE VIEW v_doctor_statistics AS
SELECT d.id AS doctor_id, d.last_name, d.first_name,
       COUNT(a.id) AS total_appointments,
       COUNT(a.id) FILTER (WHERE a.status = 'COMPLETED') AS completed_appointments,
       COUNT(a.id) FILTER (WHERE a.status = 'CANCELLED') AS cancelled_appointments,
       COUNT(a.id) FILTER (WHERE a.status = 'NO_SHOW') AS no_show_appointments,
       COALESCE(SUM(a.price_at_booking) FILTER (WHERE a.status = 'COMPLETED'), 0::numeric)
           AS completed_appointment_value
FROM doctors d
LEFT JOIN appointments a ON a.doctor_id = d.id
GROUP BY d.id, d.last_name, d.first_name;
-- completed_appointment_value is not payment revenue.
