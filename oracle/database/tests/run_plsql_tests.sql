-- ============================================================================
-- Automated Oracle PL/SQL Compilation & Unit Verification Runner (SQL*Plus)
-- Execute against target Oracle schema owner after applying V1, V2, V3 DDL.
-- ============================================================================
SET SERVEROUTPUT ON;
WHENEVER SQLERROR EXIT FAILURE;

DECLARE
    v_invalid_objs NUMBER;
    v_gross        NUMBER(19,2);
    v_ded          NUMBER(19,2);
    v_net          NUMBER(19,2);
    v_book_val     NUMBER(19,2);
    v_emp_id       VARCHAR2(36);
BEGIN
    SELECT COUNT(*) INTO v_invalid_objs
      FROM user_objects
     WHERE object_type IN ('PACKAGE', 'PACKAGE BODY', 'TRIGGER')
       AND status <> 'VALID';

    IF v_invalid_objs > 0 THEN
        RAISE_APPLICATION_ERROR(-20950, 'Found ' || v_invalid_objs || ' invalid PL/SQL objects.');
    END IF;

    pkg_hcm_payroll.calculate_net_pay(50000, 20000, 15000, 2500, 2500, 6000, 200, 8800, v_gross, v_ded, v_net);
    IF v_gross <> 90000 OR v_ded <> 15000 OR v_net <> 75000 THEN
        RAISE_APPLICATION_ERROR(-20951, 'Payroll calculation mismatch.');
    END IF;

    v_book_val := pkg_hcm_asset.calculate_book_value(120000, 12000, 36, 12);
    IF v_book_val <> 84000 THEN
        RAISE_APPLICATION_ERROR(-20952, 'Asset depreciation mismatch: expected 84000 got ' || v_book_val);
    END IF;

    -- Verify negative rollback boundary
    SAVEPOINT sp_test_rollback;
    BEGIN
        pkg_hcm_employee.register_employee('Test', 'Rollback', 'rollback@test.com', '9999999999',
            'dept-eng', 'desig-sr-swe', SYSDATE, 'verifier@hcm.com', v_emp_id);
    END;
    ROLLBACK TO sp_test_rollback;

    DBMS_OUTPUT.PUT_LINE('ALL ORACLE PL/SQL PACKAGE VERIFICATION CHECKS PASSED.');
END;
/
