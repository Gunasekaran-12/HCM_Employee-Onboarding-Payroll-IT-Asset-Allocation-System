-- ============================================================================
-- PKG_HCM_APPROVAL : Role-Scoped Governance Sign-off & Decision Audit
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_approval AS
    PROCEDURE decide_request(
        p_request_id  IN approval_requests.id%TYPE,
        p_decision    IN VARCHAR2,
        p_remarks     IN approval_requests.remarks%TYPE,
        p_actor_id    IN VARCHAR2,
        p_actor_email IN VARCHAR2,
        p_actor_role  IN VARCHAR2
    );
END pkg_hcm_approval;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_approval AS
    PROCEDURE decide_request(
        p_request_id  IN approval_requests.id%TYPE,
        p_decision    IN VARCHAR2,
        p_remarks     IN approval_requests.remarks%TYPE,
        p_actor_id    IN VARCHAR2,
        p_actor_email IN VARCHAR2,
        p_actor_role  IN VARCHAR2
    ) IS
        v_req   approval_requests%ROWTYPE;
        v_norm  VARCHAR2(20) := UPPER(TRIM(p_decision));
        v_allow BOOLEAN := FALSE;
    BEGIN
        SAVEPOINT sp_app;
        SELECT * INTO v_req FROM approval_requests WHERE id = p_request_id FOR UPDATE;
        IF v_req.status <> 'PENDING' THEN
            RAISE_APPLICATION_ERROR(-20061, 'CONFLICT: Approval request already finalized as ' || v_req.status);
        END IF;

        IF UPPER(p_actor_role) = 'SUPER_ADMIN' THEN
            v_allow := TRUE;
        ELSIF UPPER(v_req.request_type) IN ('ONBOARDING', 'DOCUMENT_VERIFICATION') AND UPPER(p_actor_role) IN ('HR_ADMIN', 'HR_MANAGER') THEN
            v_allow := TRUE;
        ELSIF UPPER(v_req.request_type) IN ('PAYROLL', 'SALARY_MODIFICATION') AND UPPER(p_actor_role) IN ('FINANCE_ADMIN', 'FINANCE_MANAGER') THEN
            v_allow := TRUE;
        ELSIF UPPER(v_req.request_type) IN ('ASSET', 'ASSET_ALLOCATION', 'ASSET_RETURN') AND UPPER(p_actor_role) = 'IT_ADMIN' THEN
            v_allow := TRUE;
        END IF;

        IF NOT v_allow THEN
            RAISE_APPLICATION_ERROR(-20062, 'FORBIDDEN: Role ' || p_actor_role || ' is not authorized for ' || v_req.request_type);
        END IF;

        UPDATE approval_requests
           SET status = CASE WHEN v_norm LIKE 'APPROV%' THEN 'APPROVED' ELSE 'REJECTED' END,
               approver_id = p_actor_id,
               approver_name = p_actor_email,
               decision_at = CURRENT_TIMESTAMP,
               remarks = p_remarks
         WHERE id = p_request_id;

        INSERT INTO approval_history (id, approval_request_id, action, actor_id, actor_name, actor_role, remarks)
        VALUES (LOWER(RAWTOHEX(SYS_GUID())), p_request_id,
                CASE WHEN v_norm LIKE 'APPROV%' THEN 'APPROVED' ELSE 'REJECTED' END,
                p_actor_id, p_actor_email, p_actor_role, p_remarks);

        pkg_hcm_audit.record_event('APPROVAL_' || v_norm, p_actor_id, p_actor_email, p_actor_role,
            v_req.target_entity_type, NVL(v_req.target_entity_id, v_req.id),
            'Decision on approval request ' || v_req.title, NULL, 'PENDING', v_norm, p_remarks);
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK TO sp_app;
            RAISE;
    END decide_request;
END pkg_hcm_approval;
/
