-- Q-01: patient search (example literal; bind parameters in the application).
SELECT id,card_number,last_name,first_name,birth_date,phone FROM patients
WHERE is_active AND (last_name ILIKE '%Демо%' OR card_number='MC-000001')
ORDER BY last_name,first_name,id;

-- Q-02: doctors by specialty.
SELECT d.id,d.last_name,d.first_name,s.name AS specialty FROM doctors d
JOIN specialties s ON s.id=d.specialty_id WHERE d.is_active AND s.name='Кардіологія'
ORDER BY d.last_name,d.first_name;

-- Q-03: services provided by a selected doctor.
SELECT m.id,m.name,m.price,m.duration_minutes FROM doctor_services ds
JOIN medical_services m ON m.id=ds.service_id JOIN doctors d ON d.id=ds.doctor_id
JOIN users u ON u.id=d.user_id
WHERE ds.is_active AND m.is_active AND d.is_active AND u.username='demo_doctor_01'
ORDER BY m.name;

-- Q-04: upcoming daily schedule in the clinic timezone; sargable range.
WITH day AS (SELECT (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Kyiv')::date + 1 AS d)
SELECT v.* FROM v_appointment_schedule v CROSS JOIN day
WHERE v.start_at >= (day.d::timestamp AT TIME ZONE 'Europe/Kyiv')
  AND v.start_at < ((day.d+1)::timestamp AT TIME ZONE 'Europe/Kyiv')
ORDER BY v.start_at,v.doctor_id;

-- Q-05: visit history (administrative projection, no clinical text).
SELECT v.* FROM v_patient_visit_history v JOIN patients p ON p.id=v.patient_id
WHERE p.card_number='MC-000001' ORDER BY v.start_at DESC;

-- Q-06: completed appointments per doctor, including zero counts.
SELECT * FROM v_doctor_statistics ORDER BY completed_appointments DESC,doctor_id;

-- Q-07: most used services by completed appointments.
SELECT s.id,s.name,COUNT(a.id) AS completed_count FROM medical_services s
LEFT JOIN appointments a ON a.service_id=s.id AND a.status='COMPLETED'
GROUP BY s.id,s.name ORDER BY completed_count DESC,s.name;

-- Q-08: agreed value of completed appointments (not actual revenue).
SELECT COALESCE(SUM(price_at_booking),0::numeric) AS completed_appointment_value
FROM appointments WHERE status='COMPLETED';

-- Q-09: patients with no completed visit.
SELECT p.id,p.card_number,p.last_name,p.first_name FROM patients p
WHERE NOT EXISTS (SELECT 1 FROM appointments a WHERE a.patient_id=p.id AND a.status='COMPLETED')
ORDER BY p.last_name,p.first_name;

-- Q-10: appointments per calendar month and status in clinic timezone.
SELECT date_trunc('month',start_at AT TIME ZONE 'Europe/Kyiv')::date AS month,
       status,COUNT(*) AS appointment_count FROM appointments
GROUP BY 1,2 ORDER BY 1,2;

-- Candidate query for index analysis; compare plans with realistic sample sizes.
EXPLAIN (ANALYZE, BUFFERS)
SELECT id,start_at,end_at,status FROM appointments
WHERE doctor_id=(SELECT d.id FROM doctors d JOIN users u ON u.id=d.user_id WHERE u.username='demo_doctor_01')
AND start_at>=CURRENT_TIMESTAMP AND start_at<CURRENT_TIMESTAMP+INTERVAL '7 days'
ORDER BY start_at;
