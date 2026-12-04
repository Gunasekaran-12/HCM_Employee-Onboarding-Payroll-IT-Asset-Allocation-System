-- ============================================================================
-- PKG_HCM_EMPLOYEE : Employee Registration, Transfers, Promotions & Exits
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_employee AS
    PROCEDURE register_employee(
        p_first_name      IN employees.first_name%TYPE,
        p_last_name       IN employees.last_name%TYPE,
        p_email           IN employees.email%TYPE,
        p_phone           IN employees.phone%TYPE,
        p_department_id   IN employees.department_id%TYPE,
        p_designation_id  IN employees.designation_id%TYPE,
        p_joining_date    IN employees.joining_date%TYPE,
        p_actor_email     IN VARCHAR2,
        p_employee_id_out OUT employees.id%TYPE
    );

    PROCEDURE approve_transfer(
        p_transfer_id IN employee_transfers.id%TYPE,
        p_actor_email IN VARCHAR2
    );

    PROCEDURE complete_exit_clearance(
        p_exit_id          IN employee_exits.id%TYPE,
        p_exception_reason IN employee_exits.clearance_exception_reason%TYPE DEFAULT NULL,
        p_actor_email      IN VARCHAR2
    );
END pkg_hcm_employee;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_employee AS
    PROCEDURE register_employee(
        p_first_name      IN employees.first_name%TYPE,
        p_last_name       IN employees.last_name%TYPE,
        p_email           IN employees.email%TYPE,
        p_phone           IN employees.phone%TYPE,
        p_department_id   IN employees.department_id%TYPE,
        p_designation_id  IN employees.designation_id%TYPE,
        p_joining_date    IN employees.joining_date%TYPE,
        p_actor_email     IN VARCHAR2,
        p_employee_id_out OUT employees.id%TYPE
    ) IS
        v_id   VARCHAR2(36) := LOWER(RAWTOHEX(SYS_GUID()));
        v_code VARCHAR2(30) := 'EMP-' || SUBSTR(UPPER(v_id), 1, 8);
    BEGIN
        SAVEPOINT sp_reg_emp;

        INSERT INTO employees (
            id, employee_code, first_name, last_name, email, phone,
            department_id, designation_id, joining_date, employment_type, status
        ) VALUES (
            v_id, v_code, p_first_name, p_last_name, LOWER(TRIM(p_email)), p_phone,
            p_department_id, p_designation_id, p_joining_date, 'FULL_TIME', 'ACTIVE'
        );

        INSERT INTO employee_history (id, employee_id, event_type, previous_value, new_value, remarks, changed_by)
        VALUES (LOWER(RAWTOHEX(SYS_GUID())), v_id, 'EMPLOYEE_CREATED', NULL, 'ACTIVE', 'Registered via Oracle PL/SQL', p_actor_email);

        pkg_hcm_audit.record_event('CREATE_EMPLOYEE', NULL, p_actor_email, 'HR_ADMIN', 'EMPLOYEE', v_id,
            'Created employee ' || v_code, NULL, NULL, 'ACTIVE', 'Registration');

        p_employee_id_out := v_id;
    EXCEPTION
        WHEN DUP_VAL_ON_INDEX THEN
            ROLLBACK TO sp_reg_emp;
            RAISE_APPLICATION_ERROR(-20021, 'CONFLICT: Duplicate employee email or code.');
        WHEN OTHERS THEN
            ROLLBACK TO sp_reg_emp;
            RAISE;
    END register_employee;

    PROCEDURE approve_transfer(
        p_transfer_id IN employee_transfers.id%TYPE,
        p_actor_email IN VARCHAR2
    ) IS
        v_rec employee_transfers%ROWTYPE;
    BEGIN
        SAVEPOINT sp_transfer;
        SELECT * INTO v_rec FROM employee_transfers WHERE id = p_transfer_id FOR UPDATE;
        IF v_rec.status <> 'PENDING' THEN
            RAISE_APPLICATION_ERROR(-20022, 'CONFLICT: Transfer already finalized.');
        END IF;

        UPDATE employees
           SET department_id = v_rec.to_department_id,
               designation_id = v_rec.to_designation_id
         WHERE id = v_rec.employee_id;

        UPDATE employee_transfers
           SET status = 'APPROVED', approved_by = p_actor_email, approved_at = CURRENT_TIMESTAMP
         WHERE id = p_transfer_id;

        INSERT INTO employee_history (id, employee_id, event_type, previous_value, new_value, remarks, changed_by)
        VALUES (LOWER(RAWTOHEX(SYS_GUID())), v_rec.employee_id, v_rec.change_type,
                v_rec.from_department_id || '/' || v_rec.from_designation_id,
                v_rec.to_department_id || '/' || v_rec.to_designation_id,
                v_rec.reason, p_actor_email);

        pkg_hcm_audit.record_event('APPROVE_' || v_rec.change_type, NULL, p_actor_email, 'HR_ADMIN',
            'EMPLOYEE', v_rec.employee_id, 'Approved department transfer/promotion', NULL,
            v_rec.from_designation_id, v_rec.to_designation_id, v_rec.reason);
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK TO sp_transfer;
            RAISE;
    END approve_transfer;

    PROCEDURE complete_exit_clearance(
        p_exit_id          IN employee_exits.id%TYPE,
        p_exception_reason IN employee_exits.clearance_exception_reason%TYPE DEFAULT NULL,
        p_actor_email      IN VARCHAR2
    ) IS
        v_exit        employee_exits%ROWTYPE;
        v_unresolved  NUMBER;
    BEGIN
        SAVEPOINT sp_exit;
        SELECT * INTO v_exit FROM employee_exits WHERE id = p_exit_id FOR UPDATE;

        SELECT COUNT(*) INTO v_unresolved
          FROM asset_exit_recoveries
         WHERE exit_id = p_exit_id
           AND recovery_status IN ('PENDING_RETURN', 'MISSING_WRITEOFF');

        IF v_unresolved > 0 AND (p_exception_reason IS NULL OR LENGTH(TRIM(p_exception_reason)) = 0) THEN
            RAISE_APPLICATION_ERROR(-20023, 'EXIT_BLOCKED: ' || v_unresolved || ' assigned IT assets remain unreturned. Return assets or record an authorized exception reason.');
        END IF;

        UPDATE employee_exits
           SET status = 'COMPLETED',
               asset_clearance_status = CASE WHEN v_unresolved = 0 THEN 'CLEARED' ELSE 'EXCEPTION_APPROVED' END,
               clearance_exception_reason = p_exception_reason,
               approved_by = p_actor_email,
               approved_at = CURRENT_TIMESTAMP
         WHERE id = p_exit_id;

        UPDATE employees SET status = 'TERMINATED' WHERE id = v_exit.employee_id;

        pkg_hcm_audit.record_event('COMPLETE_EMPLOYEE_EXIT', NULL, p_actor_email, 'HR_ADMIN',
            'EMPLOYEE_EXIT', p_exit_id, 'Finalized employee exit clearance', NULL, v_exit.status, 'COMPLETED', p_exception_reason);
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK TO sp_exit;
            RAISE;
    END complete_exit_clearance;
END pkg_hcm_employee;
/
