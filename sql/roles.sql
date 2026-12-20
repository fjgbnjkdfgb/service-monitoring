DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'monitoring_admin') THEN
        CREATE ROLE monitoring_admin LOGIN PASSWORD 'Admin_12345';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'monitoring_app') THEN
        CREATE ROLE monitoring_app LOGIN PASSWORD 'App_12345';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'monitoring_viewer') THEN
        CREATE ROLE monitoring_viewer LOGIN PASSWORD 'Viewer_12345';
    END IF;
END;
$$;

GRANT CONNECT ON DATABASE service_monitoring TO monitoring_admin, monitoring_app, monitoring_viewer;
GRANT USAGE ON SCHEMA public TO monitoring_admin, monitoring_app, monitoring_viewer;
GRANT CREATE ON SCHEMA public TO monitoring_admin;

REVOKE ALL ON ALL TABLES IN SCHEMA public FROM PUBLIC;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM PUBLIC;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA public FROM PUBLIC;
REVOKE ALL ON ALL PROCEDURES IN SCHEMA public FROM PUBLIC;

GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO monitoring_admin;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO monitoring_admin;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO monitoring_admin;
GRANT EXECUTE ON ALL PROCEDURES IN SCHEMA public TO monitoring_admin;

GRANT SELECT, INSERT, UPDATE, DELETE ON users, monitored_services, availability_checks TO monitoring_app;
GRANT SELECT, INSERT ON audit_log TO monitoring_app;
GRANT SELECT, INSERT, UPDATE ON backup_log TO monitoring_app;
GRANT SELECT ON v_service_status, v_availability_24h, v_downtime_periods, v_checks_security_invoker TO monitoring_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO monitoring_app;
GRANT EXECUTE ON FUNCTION calc_availability_percent(BIGINT, TIMESTAMP, TIMESTAMP) TO monitoring_app;

GRANT SELECT ON v_service_status, v_availability_24h, v_downtime_periods TO monitoring_viewer;
GRANT EXECUTE ON FUNCTION calc_availability_percent(BIGINT, TIMESTAMP, TIMESTAMP) TO monitoring_viewer;

GRANT EXECUTE ON PROCEDURE refresh_service_status(BIGINT) TO monitoring_admin;
