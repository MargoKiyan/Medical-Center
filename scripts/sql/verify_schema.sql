\set ON_ERROR_STOP on
-- Read-only catalogue checks; does not replace the supplied verify_constraints.sql.
BEGIN TRANSACTION READ ONLY;
DO $$
DECLARE
    domain_names text[] := ARRAY['roles','users','patients','specialties','doctors',
        'medical_services','doctor_services','doctor_schedules','appointments','medical_records'];
    domain_ids oid[];
    actual bigint;
    expected record;
BEGIN
    SELECT array_agg(c.oid) INTO domain_ids
    FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
    WHERE n.nspname='public' AND c.relkind='r' AND c.relname=ANY(domain_names);
    IF coalesce(cardinality(domain_ids),0) <> 10 THEN
        RAISE EXCEPTION 'Expected 10 domain tables, found %', coalesce(cardinality(domain_ids),0);
    END IF;
    SELECT count(*) INTO actual FROM pg_attribute
    WHERE attrelid=ANY(domain_ids) AND attnum>0 AND NOT attisdropped;
    IF actual <> 72 THEN RAISE EXCEPTION 'Expected 72 attributes, found %',actual; END IF;
    FOR expected IN SELECT * FROM (VALUES ('p',10),('f',10),('u',7),('c',24),('x',3)) AS v(kind,total)
    LOOP
        SELECT count(*) INTO actual FROM pg_constraint
        WHERE conrelid=ANY(domain_ids) AND contype::text=expected.kind;
        IF actual <> expected.total THEN
            RAISE EXCEPTION 'Constraint %: expected %, found %',expected.kind,expected.total,actual;
        END IF;
    END LOOP;
    SELECT count(*) INTO actual FROM pg_index i
    JOIN pg_class idx ON idx.oid=i.indexrelid
    JOIN pg_am am ON am.oid=idx.relam
    WHERE i.indrelid=ANY(domain_ids) AND am.amname='btree'
      AND i.indisvalid AND i.indisready
      AND NOT EXISTS (SELECT 1 FROM pg_constraint co WHERE co.conindid=i.indexrelid);
    IF actual <> 10 THEN RAISE EXCEPTION 'Expected 10 additional B-tree indexes, found %',actual; END IF;
    SELECT count(*) INTO actual FROM information_schema.views
    WHERE table_schema='public' AND table_name IN
        ('v_appointment_schedule','v_patient_visit_history','v_doctor_statistics');
    IF actual <> 3 THEN RAISE EXCEPTION 'Expected 3 domain views, found %',actual; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_extension WHERE extname='btree_gist') THEN
        RAISE EXCEPTION 'btree_gist is not installed';
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint co
        WHERE co.conrelid='public.appointments'::regclass
          AND co.confrelid='public.doctor_services'::regclass AND co.contype='f'
          AND (SELECT array_agg(a.attname::text ORDER BY k.ord)
               FROM unnest(co.conkey) WITH ORDINALITY AS k(num,ord)
               JOIN pg_attribute a ON a.attrelid=co.conrelid AND a.attnum=k.num)
              = ARRAY['doctor_id','service_id']
          AND (SELECT array_agg(a.attname::text ORDER BY k.ord)
               FROM unnest(co.confkey) WITH ORDINALITY AS k(num,ord)
               JOIN pg_attribute a ON a.attrelid=co.confrelid AND a.attnum=k.num)
              = ARRAY['doctor_id','service_id']
    ) THEN RAISE EXCEPTION 'Missing composite appointment -> doctor_services FK'; END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint co
        WHERE co.conrelid='public.doctor_services'::regclass AND co.contype='p'
          AND (SELECT array_agg(a.attname::text ORDER BY k.ord)
               FROM unnest(co.conkey) WITH ORDINALITY AS k(num,ord)
               JOIN pg_attribute a ON a.attrelid=co.conrelid AND a.attnum=k.num)
              = ARRAY['doctor_id','service_id']
    ) THEN RAISE EXCEPTION 'Missing composite doctor_services PK'; END IF;
    RAISE NOTICE 'Expected catalogue counts and composite keys verified';
END $$;
SELECT installed_rank, version, description, success
FROM public.flyway_schema_history ORDER BY installed_rank;
DO $$
DECLARE actual bigint;
BEGIN
    SELECT count(*) INTO actual FROM public.flyway_schema_history
    WHERE version IN ('1','2','3','4','5') AND success;
    IF actual <> 5 THEN RAISE EXCEPTION 'Expected 5 successful V1–V5 migrations, found %',actual; END IF;
    IF EXISTS (SELECT 1 FROM public.flyway_schema_history WHERE NOT success) THEN
        RAISE EXCEPTION 'Failed migrations found';
    END IF;
END $$;
ROLLBACK;
