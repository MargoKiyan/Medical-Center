-- Run via psql -v ON_ERROR_STOP=1 -f sql/verify_constraints.sql after V1-V5.
-- Independent of demo data. All test rows are rolled back; identity sequence gaps are normal.
BEGIN;
SET LOCAL TIME ZONE 'Europe/Kyiv';
CREATE TEMP TABLE medical_test_anchor(dummy integer) ON COMMIT DROP;
CREATE FUNCTION pg_temp.expect_error(label text, statement text, expected_state text, expected_constraint text DEFAULT NULL)
RETURNS void LANGUAGE plpgsql AS $$
DECLARE actual_state text; actual_constraint text;
BEGIN
    BEGIN
        EXECUTE statement;
    EXCEPTION WHEN OTHERS THEN
        GET STACKED DIAGNOSTICS actual_state=RETURNED_SQLSTATE, actual_constraint=CONSTRAINT_NAME;
        IF actual_state=expected_state AND (expected_constraint IS NULL OR actual_constraint=expected_constraint) THEN
            RAISE NOTICE 'PASS: % (%, %)', label, actual_state, actual_constraint;
            RETURN;
        END IF;
        RAISE EXCEPTION 'FAIL: % expected %/%, got %/%', label, expected_state, expected_constraint, actual_state, actual_constraint;
    END;
    RAISE EXCEPTION 'FAIL: % unexpectedly succeeded', label;
END $$;

DO $$
DECLARE
    suffix text := txid_current()::text;
    doctor_role bigint; receptionist_role bigint; specialty bigint;
    u1 bigint; u2 bigint; creator bigint; d1 bigint; d2 bigint; p1 bigint; p2 bigint;
    s1 bigint; s2 bigint; a1 bigint; a2 bigint; cancelled bigint;
    test_date date := CURRENT_DATE + 1000;
    t timestamptz := (CURRENT_DATE + 1000 + TIME '09:00') AT TIME ZONE 'Europe/Kyiv';
    insert_appointment text := 'INSERT INTO appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,price_at_booking) VALUES ';
BEGIN
    SELECT id INTO STRICT doctor_role FROM roles WHERE name='DOCTOR';
    SELECT id INTO STRICT receptionist_role FROM roles WHERE name='RECEPTIONIST';
    SELECT id INTO STRICT specialty FROM specialties WHERE name='Терапія';
    INSERT INTO users(username,password_hash,role_id) VALUES ('verify_d1_'||suffix,'disabled-test-placeholder',doctor_role) RETURNING id INTO u1;
    INSERT INTO users(username,password_hash,role_id) VALUES ('verify_d2_'||suffix,'disabled-test-placeholder',doctor_role) RETURNING id INTO u2;
    INSERT INTO users(username,password_hash,role_id) VALUES ('verify_rec_'||suffix,'disabled-test-placeholder',receptionist_role) RETURNING id INTO creator;
    UPDATE users SET is_active=false WHERE id IN (u1,u2,creator);
    INSERT INTO doctors(user_id,specialty_id,last_name,first_name,hire_date) VALUES (u1,specialty,'Test','D1',CURRENT_DATE) RETURNING id INTO d1;
    INSERT INTO doctors(user_id,specialty_id,last_name,first_name,hire_date) VALUES (u2,specialty,'Test','D2',CURRENT_DATE) RETURNING id INTO d2;
    INSERT INTO patients(card_number,last_name,first_name,birth_date,phone) VALUES ('V1-'||suffix,'Test','P1',DATE '1990-01-01','000') RETURNING id INTO p1;
    INSERT INTO patients(card_number,last_name,first_name,birth_date,phone) VALUES ('V2-'||suffix,'Test','P2',DATE '1990-01-01','000') RETURNING id INTO p2;
    INSERT INTO medical_services(name,price,duration_minutes) VALUES ('Verify A '||suffix,900,30) RETURNING id INTO s1;
    INSERT INTO medical_services(name,price,duration_minutes) VALUES ('Verify B '||suffix,500,30) RETURNING id INTO s2;
    INSERT INTO doctor_services(doctor_id,service_id) VALUES (d1,s1),(d2,s2);
    INSERT INTO doctor_schedules(doctor_id,work_date,start_time,end_time) VALUES (d1,test_date,'09:00','12:00'),(d2,test_date,'09:00','12:00');
    INSERT INTO doctor_schedules(doctor_id,work_date,start_time,end_time) VALUES (d1,test_date,'12:00','17:00');
    RAISE NOTICE 'PASS: adjacent working intervals';
    PERFORM pg_temp.expect_error('duplicate role', 'INSERT INTO roles(name) VALUES (''DOCTOR'')','23505','uq_roles_name');
    PERFORM pg_temp.expect_error('unknown role', 'INSERT INTO roles(name) VALUES (''UNKNOWN'')','23514','chk_roles_name');
    PERFORM pg_temp.expect_error('duplicate username', format('INSERT INTO users(username,password_hash,role_id) VALUES (%L,''x'',%s)','verify_d1_'||suffix,doctor_role),'23505','uq_users_username');
    PERFORM pg_temp.expect_error('duplicate card',format('UPDATE patients SET card_number=%L WHERE id=%s','V1-'||suffix,p2),'23505','uq_patients_card_number');
    PERFORM pg_temp.expect_error('duplicate doctor profile',format('INSERT INTO doctors(user_id,specialty_id,last_name,first_name,hire_date) VALUES (%s,%s,''X'',''Y'',CURRENT_DATE)',u1,specialty),'23505','uq_doctors_user');
    PERFORM pg_temp.expect_error('negative price',format('UPDATE medical_services SET price=-1 WHERE id=%s',s1),'23514','chk_services_price');
    PERFORM pg_temp.expect_error('NaN price',format('UPDATE medical_services SET price=''NaN'' WHERE id=%s',s1),'23514','chk_services_price');
    PERFORM pg_temp.expect_error('zero duration',format('UPDATE medical_services SET duration_minutes=0 WHERE id=%s',s1),'23514','chk_services_duration');
    PERFORM pg_temp.expect_error('duplicate doctor-service',format('INSERT INTO doctor_services(doctor_id,service_id) VALUES (%s,%s)',d1,s1),'23505','pk_doctor_services');
    PERFORM pg_temp.expect_error('invalid schedule',format('INSERT INTO doctor_schedules(doctor_id,work_date,start_time,end_time) VALUES (%s,%L,''18:00'',''17:00'')',d1,test_date),'23514','chk_schedules_interval');
    PERFORM pg_temp.expect_error('overlapping schedules',format('INSERT INTO doctor_schedules(doctor_id,work_date,start_time,end_time) VALUES (%s,%L,''10:00'',''11:00'')',d1,test_date),'23P01','excl_doctor_schedules_overlap');
    INSERT INTO appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,price_at_booking)
        VALUES (p1,d1,s1,creator,t,t+interval '30 min',900) RETURNING id INTO a1;
    INSERT INTO appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,price_at_booking)
        VALUES (p1,d1,s1,creator,t+interval '30 min',t+interval '60 min',900) RETURNING id INTO a2;
    RAISE NOTICE 'PASS: adjacent appointments';
    PERFORM pg_temp.expect_error('wrong doctor-service pair',insert_appointment || format('(%s,%s,%s,%s,%L,%L,900)',p2,d1,s2,creator,t+interval '2 hours',t+interval '150 min'),'23503','fk_appointments_doctor_service');
    PERFORM pg_temp.expect_error('overlapping doctor appointments',insert_appointment || format('(%s,%s,%s,%s,%L,%L,900)',p2,d1,s1,creator,t+interval '10 min',t+interval '20 min'),'23P01','excl_appointments_doctor_overlap');
    PERFORM pg_temp.expect_error('overlapping patient appointments',insert_appointment || format('(%s,%s,%s,%s,%L,%L,500)',p1,d2,s2,creator,t+interval '10 min',t+interval '20 min'),'23P01','excl_appointments_patient_overlap');
    PERFORM pg_temp.expect_error('unknown appointment status',format('UPDATE appointments SET status=''UNKNOWN'' WHERE id=%s',a1),'23514','chk_appointments_status');
    PERFORM pg_temp.expect_error('cancellation without reason',format('UPDATE appointments SET status=''CANCELLED'' WHERE id=%s',a1),'23514','chk_appointments_cancellation');
    INSERT INTO appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,price_at_booking,status,cancellation_reason)
        VALUES (p2,d1,s1,creator,t,t+interval '30 min',900,'CANCELLED','Test cancellation') RETURNING id INTO cancelled;
    INSERT INTO appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,price_at_booking,status)
        VALUES (p2,d1,s1,creator,t,t+interval '30 min',900,'NO_SHOW');
    RAISE NOTICE 'PASS: cancelled/no-show intervals do not block';
    PERFORM pg_temp.expect_error('reopening overlapping cancellation',format('UPDATE appointments SET status=''SCHEDULED'',cancellation_reason=NULL WHERE id=%s',cancelled),'23P01','excl_appointments_doctor_overlap');
    UPDATE medical_services SET price=1200 WHERE id=s1;
    IF (SELECT price_at_booking FROM appointments WHERE id=a1)<>900 THEN RAISE EXCEPTION 'FAIL: historical price changed'; END IF;
    RAISE NOTICE 'PASS: historical price remains unchanged';
    UPDATE appointments SET status='COMPLETED' WHERE id=a1;
    INSERT INTO medical_records(appointment_id,examination_results) VALUES (a1,'Synthetic test');
    PERFORM pg_temp.expect_error('second medical record',format('INSERT INTO medical_records(appointment_id,examination_results) VALUES (%s,''X'')',a1),'23505','uq_medical_records_appointment');
    PERFORM pg_temp.expect_error('delete referenced patient',format('DELETE FROM patients WHERE id=%s',p1),'23503','fk_appointments_patient');
    PERFORM pg_temp.expect_error('delete referenced service pair',format('DELETE FROM doctor_services WHERE doctor_id=%s AND service_id=%s',d1,s1),'23503','fk_appointments_doctor_service');
    IF (SELECT count(*) FROM v_patient_visit_history WHERE appointment_id=a1 AND has_medical_record)<>1
       OR (SELECT completed_appointments FROM v_doctor_statistics WHERE doctor_id=d1)<>1
       OR (SELECT completed_appointment_value FROM v_doctor_statistics WHERE doctor_id=d1)<>900
       OR (SELECT count(*) FROM v_appointment_schedule WHERE appointment_id=a2)<>1 THEN
        RAISE EXCEPTION 'FAIL: views';
    END IF;
    RAISE NOTICE 'PASS: reporting views';
    RAISE NOTICE 'All database-level checks passed; rolling back fixtures.';
END $$;
ROLLBACK;
