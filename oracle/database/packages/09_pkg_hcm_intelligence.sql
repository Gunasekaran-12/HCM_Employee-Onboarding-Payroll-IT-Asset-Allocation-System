-- ============================================================================
-- PKG_HCM_INTELLIGENCE : Payroll, Asset & Workforce Skills Analytics
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_intelligence AS
    FUNCTION count_unacknowledged_variances RETURN NUMBER;
    FUNCTION count_expiring_warranties(p_days IN NUMBER DEFAULT 60) RETURN NUMBER;
    FUNCTION count_skill_matches(
        p_employee_id    IN employees.id%TYPE,
        p_opportunity_id IN internal_opportunities.id%TYPE
    ) RETURN NUMBER;
END pkg_hcm_intelligence;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_intelligence AS
    FUNCTION count_unacknowledged_variances RETURN NUMBER IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM payroll_variance_alerts WHERE acknowledged = 0;
        RETURN v_cnt;
    END count_unacknowledged_variances;

    FUNCTION count_expiring_warranties(p_days IN NUMBER DEFAULT 60) RETURN NUMBER IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt
          FROM assets
         WHERE warranty_expiry IS NOT NULL
           AND warranty_expiry BETWEEN TRUNC(SYSDATE) AND TRUNC(SYSDATE) + NVL(p_days, 60)
           AND status <> 'RETIRED';
        RETURN v_cnt;
    END count_expiring_warranties;

    FUNCTION count_skill_matches(
        p_employee_id    IN employees.id%TYPE,
        p_opportunity_id IN internal_opportunities.id%TYPE
    ) RETURN NUMBER IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt
          FROM opportunity_required_skills ors
          JOIN employee_skills es ON es.skill_id = ors.skill_id
         WHERE ors.opportunity_id = p_opportunity_id
           AND es.employee_id = p_employee_id;
        RETURN v_cnt;
    END count_skill_matches;
END pkg_hcm_intelligence;
/
