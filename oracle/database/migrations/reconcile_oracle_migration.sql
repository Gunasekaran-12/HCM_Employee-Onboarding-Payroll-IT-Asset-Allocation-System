-- ============================================================================
-- MySQL 8 -> Oracle Database Migration & Reconciliation Verification Script
-- Validates row counts, financial checksums (NUMBER(19,2)), and FK integrity.
-- ============================================================================

SET SERVEROUTPUT ON;
DECLARE
    v_emp_cnt     NUMBER;
    v_pay_cnt     NUMBER;
    v_gross_sum   NUMBER(19,2);
    v_net_sum     NUMBER(19,2);
    v_asset_cnt   NUMBER;
    v_orphan_ps   NUMBER;
    v_orphan_aa   NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_emp_cnt FROM employees;
    SELECT COUNT(*), NVL(SUM(gross_salary), 0), NVL(SUM(net_salary), 0)
      INTO v_pay_cnt, v_gross_sum, v_net_sum FROM payslips;
    SELECT COUNT(*) INTO v_asset_cnt FROM assets;

    SELECT COUNT(*) INTO v_orphan_ps FROM payslips p
     WHERE NOT EXISTS (SELECT 1 FROM employees e WHERE e.id = p.employee_id);
    SELECT COUNT(*) INTO v_orphan_aa FROM asset_allocations a
     WHERE NOT EXISTS (SELECT 1 FROM assets s WHERE s.id = a.asset_id);

    DBMS_OUTPUT.PUT_LINE('Employees Count : ' || v_emp_cnt);
    DBMS_OUTPUT.PUT_LINE('Payslips Count  : ' || v_pay_cnt || ' | Gross=' || v_gross_sum || ' | Net=' || v_net_sum);
    DBMS_OUTPUT.PUT_LINE('Assets Count    : ' || v_asset_cnt);
    DBMS_OUTPUT.PUT_LINE('Orphan Check    : Payslips=' || v_orphan_ps || ' | Allocations=' || v_orphan_aa);

    IF v_orphan_ps > 0 OR v_orphan_aa > 0 THEN
        RAISE_APPLICATION_ERROR(-20901, 'Referential integrity verification failed after migration.');
    END IF;
END;
/
