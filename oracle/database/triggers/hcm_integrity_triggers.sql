-- ============================================================================
-- Oracle Immutability & Timestamp Integrity Triggers
-- Protects audit_logs against tampering and approved payslips against mutation.
-- ============================================================================

CREATE OR REPLACE TRIGGER trg_audit_logs_immutable
BEFORE UPDATE OR DELETE ON audit_logs
FOR EACH ROW
BEGIN
    RAISE_APPLICATION_ERROR(-20091, 'COMPLIANCE_VIOLATION: audit_logs records are strictly append-only and cannot be modified or deleted.');
END;
/

CREATE OR REPLACE TRIGGER trg_payslip_approved_immutable
BEFORE UPDATE OF gross_salary, total_deductions, net_salary, basic_salary OR DELETE ON payslips
FOR EACH ROW
WHEN (OLD.payment_status IN ('APPROVED', 'PAID'))
BEGIN
    RAISE_APPLICATION_ERROR(-20092, 'FINANCIAL_CONTROL: Approved or paid payslips cannot be modified or deleted.');
END;
/

CREATE OR REPLACE TRIGGER trg_employees_upd_ts
BEFORE UPDATE ON employees
FOR EACH ROW
BEGIN
    :NEW.updated_at := CURRENT_TIMESTAMP;
END;
/

CREATE OR REPLACE TRIGGER trg_assets_upd_ts
BEFORE UPDATE ON assets
FOR EACH ROW
BEGIN
    :NEW.updated_at := CURRENT_TIMESTAMP;
END;
/
