-- ============================================================================
-- PKG_HCM_LIFECYCLE : Employee Readiness Engine & Bottleneck Detection
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_lifecycle AS
    FUNCTION get_employee_readiness(
        p_onboarding_id IN onboarding_records.id%TYPE
    ) RETURN NUMBER;

    PROCEDURE refresh_stage_snapshot(
        p_onboarding_id IN onboarding_records.id%TYPE,
        p_employee_id   IN employees.id%TYPE
    );
END pkg_hcm_lifecycle;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_lifecycle AS
    FUNCTION get_employee_readiness(
        p_onboarding_id IN onboarding_records.id%TYPE
    ) RETURN NUMBER IS
        v_total     NUMBER := 0;
        v_done      NUMBER := 0;
    BEGIN
        SELECT COUNT(*), NVL(SUM(CASE WHEN is_completed = 1 THEN 1 ELSE 0 END), 0)
          INTO v_total, v_done
          FROM onboarding_tasks
         WHERE onboarding_id = p_onboarding_id;

        IF v_total = 0 THEN
            RETURN 0;
        END IF;
        RETURN ROUND((v_done * 100) / v_total);
    END get_employee_readiness;

    PROCEDURE refresh_stage_snapshot(
        p_onboarding_id IN onboarding_records.id%TYPE,
        p_employee_id   IN employees.id%TYPE
    ) IS
        v_score NUMBER := get_employee_readiness(p_onboarding_id);
        v_block_dept VARCHAR2(80);
    BEGIN
        BEGIN
            SELECT assigned_department INTO v_block_dept
              FROM (SELECT assigned_department FROM onboarding_tasks
                     WHERE onboarding_id = p_onboarding_id AND is_completed = 0
                     ORDER BY due_date ASC NULLS LAST)
             WHERE ROWNUM = 1;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                v_block_dept := NULL;
        END;

        MERGE INTO lifecycle_stages dst
        USING (SELECT p_onboarding_id AS onb_id FROM dual) src
           ON (dst.onboarding_id = src.onb_id)
        WHEN MATCHED THEN
            UPDATE SET readiness_score = v_score,
                       employee_id = p_employee_id,
                       blocking_department = v_block_dept,
                       stage_status = CASE WHEN v_score = 100 THEN 'READY' ELSE 'IN_PROGRESS' END,
                       updated_at = CURRENT_TIMESTAMP
        WHEN NOT MATCHED THEN
            INSERT (id, employee_id, onboarding_id, stage_code, stage_status, readiness_score, blocking_department)
            VALUES (LOWER(RAWTOHEX(SYS_GUID())), p_employee_id, p_onboarding_id, 'ONBOARDING',
                    CASE WHEN v_score = 100 THEN 'READY' ELSE 'IN_PROGRESS' END, v_score, v_block_dept);
    END refresh_stage_snapshot;
END pkg_hcm_lifecycle;
/
