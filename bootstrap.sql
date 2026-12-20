-- psql: run the whole file as an administrator.
-- pgAdmin: connect to ai_feed_db and execute only BEGIN through COMMIT.
\set ON_ERROR_STOP on
SELECT 'CREATE DATABASE ai_feed_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'ai_feed_db')
\gexec
\connect ai_feed_db

BEGIN;

DO $$
DECLARE
    service text;
BEGIN
    IF current_database() <> 'ai_feed_db' THEN
        RAISE EXCEPTION 'Connect to ai_feed_db before running this script';
    END IF;

    REVOKE CREATE ON SCHEMA public FROM PUBLIC;
    FOREACH service IN ARRAY ARRAY[
        'user_service', 'post_service', 'follow_service',
        'feed_service', 'interaction_service'
    ] LOOP
        IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = service) THEN
            EXECUTE format('CREATE ROLE %I LOGIN', service);
        END IF;
        EXECUTE format('CREATE SCHEMA IF NOT EXISTS %I AUTHORIZATION %I', service, service);
        EXECUTE format('ALTER ROLE %I IN DATABASE ai_feed_db SET search_path = %I',
                       service, service);
    END LOOP;
END $$;
COMMIT;
