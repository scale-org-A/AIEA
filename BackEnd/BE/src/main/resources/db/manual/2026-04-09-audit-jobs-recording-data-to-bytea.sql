-- Convert audit_jobs.recording_data from oid (large object) to bytea.
-- Run once in PostgreSQL when existing schema has recording_data as oid.

DO $$
DECLARE
    col_type text;
BEGIN
    SELECT data_type
      INTO col_type
      FROM information_schema.columns
     WHERE table_schema = 'public'
       AND table_name = 'audit_jobs'
       AND column_name = 'recording_data';

    IF col_type = 'oid' THEN
        ALTER TABLE public.audit_jobs
            ALTER COLUMN recording_data TYPE bytea
            USING CASE
                WHEN recording_data IS NULL THEN NULL
                ELSE lo_get(recording_data)
            END;
    END IF;
END $$;
