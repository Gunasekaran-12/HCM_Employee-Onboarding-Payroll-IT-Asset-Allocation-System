-- ============================================================================
-- PKG_HCM_ONBOARDING : Readiness Score & Dependent Task Verification
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_onboarding AS
    FUNCTION calculate_progress_pct(
        p_onboarding_id IN onboarding_records.id%TYPE
    ) RETURN NUMBER;

    PROCEDURE complete_task(
        p_task_id     IN onboarding_tasks.id%TYPE,
        p_actor_email IN VARCHAR2
    );
END pkg_hcm_onboarding;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_onboarding AS
    FUNCTION calculate_progress_pct(
        p_onboarding_id IN onboarding_records.id%TYPE
    ) RETURN NUMBER IS
        v_total     NUMBER := 0;
        v_completed NUMBER := 0;
    BEGIN
        SELECT COUNT(*), NVL(SUM(CASE WHEN is_completed = 1 THEN 1 ELSE 0 END), 0)
          INTO v_total, v_completed
          FROM onboarding_tasks
         WHERE onboarding_id = p_onboarding_id;

        IF v_total = 0 THEN
            RETURN 0;
        END IF;
        RETURN ROUND((v_completed * 100) / v_total);
    END calculate_progress_pct;

    PROCEDURE complete_task(
        p_task_id     IN onboarding_tasks.id%TYPE,
        p_actor_email IN VARCHAR2
    ) IS
        v_task         onboarding_tasks%ROWTYPE;
        v_open_deps    NUMBER;
        v_pct          NUMBER;
    BEGIN
        SAVEPOINT sp_task;
        SELECT * INTO v_task FROM onboarding_tasks WHERE id = p_task_id FOR UPDATE;

        SELECT COUNT(*) INTO v_open_deps
          FROM lifecycle_task_dependencies d
          JOIN onboarding_tasks dep ON dep.id = d.depends_on_task_id
         WHERE d.task_id = p_task_id
           AND dep.is_completed = 0;

        IF v_open_deps > 0 THEN
            RAISE_APPLICATION_ERROR(-20031, 'TASK_BLOCKED: Prerequisite onboarding dependencies remain incomplete.');
        END IF;

        UPDATE onboarding_tasks
           SET is_completed = 1,
               status = 'COMPLETED',
               completed_at = CURRENT_TIMESTAMP,
               completed_by = p_actor_email,
               is_blocked = 0,
               blocking_reason = NULL
         WHERE id = p_task_id;

        v_pct := calculate_progress_pct(v_task.onboarding_id);
        UPDATE onboarding_records
           SET progress_percent = v_pct,
               status = CASE WHEN v_pct = 100 THEN 'PENDING_APPROVAL' ELSE 'IN_PROGRESS' END,
               updated_at = CURRENT_TIMESTAMP
         WHERE id = v_task.onboarding_id;
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK TO sp_task;
            RAISE;
    END complete_task;
END pkg_hcm_onboarding;
/
