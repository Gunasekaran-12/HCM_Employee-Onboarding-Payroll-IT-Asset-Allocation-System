-- ============================================================================
-- Oracle Least-Privilege Schema Owner & Application Service Account Setup
-- Run as DBA only during initial database provisioning. Never use SYS/SYSTEM
-- in application connection pools (use hcm_app in application-prod.yml).
-- ============================================================================

-- Schema Owner (holds tables, packages, triggers)
CREATE USER hcm_owner IDENTIFIED BY "&HCM_OWNER_PWD"
    DEFAULT TABLESPACE users
    TEMPORARY TABLESPACE temp
    QUOTA UNLIMITED ON users;

GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,
      CREATE PROCEDURE, CREATE TRIGGER, CREATE TYPE TO hcm_owner;

-- Least-Privilege Application Account (used by Spring Boot & Forms Runtime)
CREATE USER hcm_app IDENTIFIED BY "&HCM_APP_PWD"
    DEFAULT TABLESPACE users
    TEMPORARY TABLESPACE temp;

GRANT CREATE SESSION TO hcm_app;
-- Note: Object grants (SELECT/INSERT/UPDATE on transactional tables and
-- EXECUTE on PKG_HCM_* packages) are granted after schema deployment;
-- DELETE on audit_logs and approved payslips is intentionally withheld.
