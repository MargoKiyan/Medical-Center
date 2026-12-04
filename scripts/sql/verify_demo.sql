\set ON_ERROR_STOP on
-- Read-only verification of the separate synthetic demonstration database.
BEGIN TRANSACTION READ ONLY;
DO $$
DECLARE expected record; actual bigint;
BEGIN
    FOR expected IN SELECT * FROM (VALUES
        ('roles',3),('users',15),('specialties',7),('doctors',12),('patients',100),
        ('medical_services',20),('doctor_services',36),('doctor_schedules',240),
        ('appointments',500),('medical_records',350)) AS v(name,total)
    LOOP
        EXECUTE format('SELECT count(*) FROM public.%I',expected.name) INTO actual;
        IF actual <> expected.total THEN
            RAISE EXCEPTION '%: expected %, got %',expected.name,expected.total,actual;
        END IF;
        RAISE NOTICE 'PASS: % = %',expected.name,actual;
    END LOOP;
    IF EXISTS (SELECT 1 FROM appointments a LEFT JOIN doctor_services ds
               ON ds.doctor_id=a.doctor_id AND ds.service_id=a.service_id
               WHERE ds.doctor_id IS NULL) THEN
        RAISE EXCEPTION 'Invalid doctor/service combination';
    END IF;
    IF EXISTS (SELECT 1 FROM appointments a LEFT JOIN medical_records m ON m.appointment_id=a.id
               WHERE a.status='COMPLETED' AND m.id IS NULL) THEN
        RAISE EXCEPTION 'Completed appointment without medical record';
    END IF;
    IF EXISTS (SELECT 1 FROM medical_records m JOIN appointments a ON a.id=m.appointment_id
               WHERE a.status IN ('CANCELLED','NO_SHOW')) THEN
        RAISE EXCEPTION 'Clinical record for cancelled/no-show appointment';
    END IF;
    IF EXISTS (SELECT 1 FROM appointments a JOIN appointments b ON a.id<b.id
               AND (a.doctor_id=b.doctor_id OR a.patient_id=b.patient_id)
               AND tstzrange(a.start_at,a.end_at,'[)') && tstzrange(b.start_at,b.end_at,'[)')
               WHERE a.status NOT IN ('CANCELLED','NO_SHOW')
                 AND b.status NOT IN ('CANCELLED','NO_SHOW')) THEN
        RAISE EXCEPTION 'Overlapping active appointments';
    END IF;
    IF EXISTS (SELECT 1 FROM doctor_schedules a JOIN doctor_schedules b
               ON a.id<b.id AND a.doctor_id=b.doctor_id
               AND tsrange(a.work_date+a.start_time,a.work_date+a.end_time,'[)')
                   && tsrange(b.work_date+b.start_time,b.work_date+b.end_time,'[)')) THEN
        RAISE EXCEPTION 'Overlapping doctor schedules';
    END IF;
    IF EXISTS (SELECT 1 FROM appointments a WHERE NOT EXISTS (
               SELECT 1 FROM doctor_schedules s WHERE s.doctor_id=a.doctor_id
               AND a.start_at >= ((s.work_date+s.start_time) AT TIME ZONE 'Europe/Kyiv')
               AND a.end_at <= ((s.work_date+s.end_time) AT TIME ZONE 'Europe/Kyiv'))) THEN
        RAISE EXCEPTION 'Appointment outside working schedule';
    END IF;
    RAISE NOTICE 'PASS: demo relationships, clinical records and time intervals';
END $$;
SELECT status,count(*) FROM appointments GROUP BY status ORDER BY status;
ROLLBACK;
