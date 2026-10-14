-- Run as the owner of the tables after 001-init-schema.sql.
-- togethub_app must already exist. No passwords belong in this file.
BEGIN;
DO $$
BEGIN
    IF current_database() <> 'togethub' THEN
        RAISE EXCEPTION 'Connect to the togethub database before applying this file';
    END IF;
END $$;
GRANT CONNECT ON DATABASE togethub TO togethub_app;
GRANT USAGE ON SCHEMA public TO togethub_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO togethub_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO togethub_app;
COMMIT;
