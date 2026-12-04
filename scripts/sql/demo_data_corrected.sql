-- ONLY for a separate, disposable development database after V1-V5.
-- Supply demo_password_hash via psql; use scripts/init-training.py to prompt securely.
-- DO NOT use on any real/shared medical database. Run once; guard rejects populated tables.
BEGIN;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM users) OR EXISTS (SELECT 1 FROM patients)
       OR EXISTS (SELECT 1 FROM doctors) OR EXISTS (SELECT 1 FROM medical_services)
       OR EXISTS (SELECT 1 FROM doctor_services) OR EXISTS (SELECT 1 FROM doctor_schedules)
       OR EXISTS (SELECT 1 FROM appointments) OR EXISTS (SELECT 1 FROM medical_records) THEN
        RAISE EXCEPTION 'Demo seed requires empty operational tables';
    END IF;
END $$;

INSERT INTO users(username,password_hash,role_id,created_at)
SELECT u.username, :'demo_password_hash', r.id, CURRENT_TIMESTAMP - INTERVAL '365 days'
FROM (
    SELECT 'demo_admin' AS username, 'ADMIN' AS role_name
    UNION ALL SELECT 'demo_reception_' || n, 'RECEPTIONIST' FROM generate_series(1,2) n
    UNION ALL SELECT 'demo_doctor_' || lpad(n::text,2,'0'), 'DOCTOR' FROM generate_series(1,12) n
) u JOIN roles r ON r.name=u.role_name;

CREATE TEMP TABLE demo_specialties(n INTEGER PRIMARY KEY, name TEXT) ON COMMIT DROP;
INSERT INTO demo_specialties VALUES
    (1,'Терапія'),(2,'Кардіологія'),(3,'Неврологія'),(4,'Дерматологія'),
    (5,'Ендокринологія'),(6,'Офтальмологія'),(7,'Отоларингологія');

INSERT INTO doctors(user_id,specialty_id,last_name,first_name,hire_date,qualification)
SELECT u.id,s.id,'Демо-лікар-' || lpad(series.n::text,2,'0'),'Тестовий',
       (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Kyiv')::date - 365,
       'Синтетичний демонстраційний профіль'
FROM generate_series(1,12) AS series(n)
JOIN users u ON u.username='demo_doctor_' || lpad(series.n::text,2,'0')
JOIN demo_specialties ds ON ds.n=(series.n-1)%7+1
JOIN specialties s ON s.name=ds.name;

INSERT INTO patients(card_number,last_name,first_name,birth_date,gender,phone,email,created_at)
SELECT 'MC-' || lpad(n::text,6,'0'), 'Демо-пацієнт-' || lpad(n::text,3,'0'), 'Тестовий',
       DATE '1980-01-01' + (n*71), CASE WHEN n%2=0 THEN 'FEMALE' ELSE 'MALE' END,
       '000' || lpad(n::text,7,'0'), 'patient' || n || '@example.invalid',
       CURRENT_TIMESTAMP - INTERVAL '30 days'
FROM generate_series(1,100) n;

CREATE TEMP TABLE demo_catalog(n INTEGER PRIMARY KEY, specialty_n INTEGER, name TEXT,
    price NUMERIC(10,2), minutes INTEGER) ON COMMIT DROP;
INSERT INTO demo_catalog VALUES
    (1,1,'Первинна консультація терапевта',700,30),
    (2,1,'Повторна консультація терапевта',500,20),
    (3,2,'Первинна консультація кардіолога',900,30),
    (4,2,'Повторна консультація кардіолога',650,20),
    (5,3,'Первинна консультація невролога',900,40),
    (6,3,'Повторна консультація невролога',650,20),
    (7,4,'Первинна консультація дерматолога',800,30),
    (8,4,'Повторна консультація дерматолога',600,20),
    (9,5,'Первинна консультація ендокринолога',850,30),
    (10,5,'Повторна консультація ендокринолога',600,20),
    (11,6,'Первинна консультація офтальмолога',850,30),
    (12,6,'Повторна консультація офтальмолога',600,20),
    (13,7,'Первинна консультація отоларинголога',800,30),
    (14,7,'Повторна консультація отоларинголога',550,20),
    (15,2,'Електрокардіографія',450,15),
    (16,4,'Дерматоскопія',600,20),
    (17,6,'Перевірка зору',450,20),
    (18,3,'Оцінювання неврологічного статусу',650,30),
    (19,7,'Отоскопія',450,15),
    (20,NULL,'Консультація щодо результатів обстеження',500,20);
INSERT INTO medical_services(name,price,duration_minutes)
SELECT name,price,minutes FROM demo_catalog;

-- Exactly three offered services per doctor: two specialty consultations plus one extra.
INSERT INTO doctor_services(doctor_id,service_id)
SELECT d.id,s.id FROM doctors d
JOIN specialties sp ON sp.id=d.specialty_id
JOIN demo_specialties ds ON ds.name=sp.name
JOIN demo_catalog c ON c.n IN (ds.n*2-1,ds.n*2,
    CASE ds.n WHEN 2 THEN 15 WHEN 3 THEN 18 WHEN 4 THEN 16 WHEN 6 THEN 17 WHEN 7 THEN 19 ELSE 20 END)
JOIN medical_services s ON s.name=c.name;

-- 20 dates per doctor, no overlaps, no real patient information.
INSERT INTO doctor_schedules(doctor_id,work_date,start_time,end_time)
SELECT d.id,(CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Kyiv')::date + off,
       TIME '09:00', TIME '17:00'
FROM doctors d CROSS JOIN generate_series(-10,10) off WHERE off<>0;

-- 350 completed + 30 no-shows + 20 cancelled + 100 scheduled.
WITH slots AS (
    SELECT ds.doctor_id, ds.work_date, slot,
           row_number() OVER (PARTITION BY (ds.work_date < (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Kyiv')::date)
                             ORDER BY ds.work_date, ds.doctor_id, slot) AS rn,
           ds.work_date < (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Kyiv')::date AS past
    FROM doctor_schedules ds CROSS JOIN generate_series(0,3) slot
), selected AS (
    SELECT *, CASE WHEN NOT past THEN 'SCHEDULED' WHEN rn<=350 THEN 'COMPLETED'
                   WHEN rn<=380 THEN 'NO_SHOW' ELSE 'CANCELLED' END AS booking_status
    FROM slots WHERE (past AND rn<=400) OR (NOT past AND rn<=100)
), offers AS (
    SELECT ds.doctor_id, ds.service_id, ms.price, ms.duration_minutes,
           row_number() OVER (PARTITION BY ds.doctor_id ORDER BY ds.service_id) AS offer_no
    FROM doctor_services ds JOIN medical_services ms ON ms.id=ds.service_id
), prepared AS (
    SELECT a.*, p.id AS patient_id, offer.service_id, offer.price, offer.duration_minutes,
           ((a.work_date + TIME '09:00' + a.slot * INTERVAL '1 hour') AT TIME ZONE 'Europe/Kyiv') AS starts
    FROM selected a
    JOIN patients p ON p.card_number='MC-' || lpad((((a.rn-1)%100)+1)::text,6,'0')
    JOIN offers offer ON offer.doctor_id=a.doctor_id AND offer.offer_no=(a.rn-1)%3+1
)
INSERT INTO appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,
    price_at_booking,status,cancellation_reason,created_at,updated_at)
SELECT patient_id,doctor_id,service_id,(SELECT id FROM users WHERE username='demo_reception_1'),
    starts,starts+duration_minutes*INTERVAL '1 minute',price,booking_status,
    CASE WHEN booking_status='CANCELLED' THEN 'Демонстраційне скасування' END,
    CASE WHEN past THEN starts-INTERVAL '1 day' ELSE CURRENT_TIMESTAMP END,
    CASE WHEN booking_status='COMPLETED' THEN starts+duration_minutes*INTERVAL '1 minute'
         WHEN booking_status='NO_SHOW' THEN starts+duration_minutes*INTERVAL '1 minute'
         WHEN booking_status='CANCELLED' THEN starts-INTERVAL '1 hour' ELSE CURRENT_TIMESTAMP END
FROM prepared;

INSERT INTO medical_records(appointment_id,examination_results,notes,created_at,updated_at)
SELECT id,'Демонстраційний результат огляду (вигадані дані).',
       'Не є медичним висновком.',end_at,end_at
FROM appointments WHERE status='COMPLETED';

DO $$
BEGIN
    IF (SELECT count(*) FROM users)<>15 OR (SELECT count(*) FROM doctors)<>12
       OR (SELECT count(*) FROM patients)<>100 OR (SELECT count(*) FROM medical_services)<>20
       OR (SELECT count(*) FROM doctor_services)<>36 OR (SELECT count(*) FROM doctor_schedules)<>240
       OR (SELECT count(*) FROM appointments)<>500 OR (SELECT count(*) FROM medical_records)<>350 THEN
        RAISE EXCEPTION 'Unexpected demo row counts';
    END IF;
END $$;
COMMIT;
