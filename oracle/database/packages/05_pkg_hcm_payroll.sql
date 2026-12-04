-- ============================================================================
-- PKG_HCM_PAYROLL : Decimal-Safe Compensation, Simulation & Duplicate Guard
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_payroll AS
    PROCEDURE calculate_net_pay(
        p_basic            IN NUMBER,
        p_hra              IN NUMBER,
        p_special_allow    IN NUMBER,
        p_conveyance       IN NUMBER,
        p_bonus            IN NUMBER,
        p_pf               IN NUMBER,
        p_pt               IN NUMBER,
        p_tds              IN NUMBER,
        p_gross_out        OUT NUMBER,
        p_deductions_out   OUT NUMBER,
        p_net_out          OUT NUMBER
    );

    PROCEDURE detect_salary_variance(
        p_employee_id IN employees.id%TYPE,
        p_new_gross   IN NUMBER,
        p_period      IN VARCHAR2,
        p_actor_email IN VARCHAR2
    );
END pkg_hcm_payroll;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_payroll AS
    PROCEDURE calculate_net_pay(
        p_basic            IN NUMBER,
        p_hra              IN NUMBER,
        p_special_allow    IN NUMBER,
        p_conveyance       IN NUMBER,
        p_bonus            IN NUMBER,
        p_pf               IN NUMBER,
        p_pt               IN NUMBER,
        p_tds              IN NUMBER,
        p_gross_out        OUT NUMBER,
        p_deductions_out   OUT NUMBER,
        p_net_out          OUT NUMBER
    ) IS
    BEGIN
        IF NVL(p_basic, 0) < 0 OR NVL(p_hra, 0) < 0 OR NVL(p_pf, 0) < 0 OR NVL(p_tds, 0) < 0 THEN
            RAISE_APPLICATION_ERROR(-20041, 'PAYROLL_VALIDATION: Salary components cannot be negative.');
        END IF;

        p_gross_out := ROUND(NVL(p_basic, 0) + NVL(p_hra, 0) + NVL(p_special_allow, 0) + NVL(p_conveyance, 0) + NVL(p_bonus, 0), 2);
        p_deductions_out := ROUND(NVL(p_pf, 0) + NVL(p_pt, 0) + NVL(p_tds, 0), 2);

        IF p_deductions_out > p_gross_out THEN
            RAISE_APPLICATION_ERROR(-20042, 'PAYROLL_VALIDATION: Total deductions cannot exceed gross pay.');
        END IF;

        p_net_out := ROUND(p_gross_out - p_deductions_out, 2);
    END calculate_net_pay;

    PROCEDURE detect_salary_variance(
        p_employee_id IN employees.id%TYPE,
        p_new_gross   IN NUMBER,
        p_period      IN VARCHAR2,
        p_actor_email IN VARCHAR2
    ) IS
        v_prev_gross NUMBER(19,2);
        v_pct        NUMBER(7,2);
    BEGIN
        BEGIN
            SELECT gross_salary INTO v_prev_gross
              FROM (SELECT gross_salary FROM employee_salary_history
                     WHERE employee_id = p_employee_id AND effective_to IS NULL
                     ORDER BY effective_from DESC)
             WHERE ROWNUM = 1;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RETURN;
        END;

        IF v_prev_gross > 0 THEN
            v_pct := ROUND(((p_new_gross - v_prev_gross) / v_prev_gross) * 100, 2);
            IF ABS(v_pct) >= 15 THEN
                INSERT INTO payroll_variance_alerts (
                    id, employee_id, period, alert_type, severity,
                    previous_amount, new_amount, variance_percent, explanation, modified_by
                ) VALUES (
                    LOWER(RAWTOHEX(SYS_GUID())), p_employee_id, p_period,
                    CASE WHEN v_pct > 0 THEN 'SALARY_SPIKE' ELSE 'SALARY_DROP' END,
                    CASE WHEN ABS(v_pct) >= 30 THEN 'CRITICAL' ELSE 'WARNING' END,
                    v_prev_gross, p_new_gross, v_pct,
                    'Gross salary changed by ' || v_pct || '% (' || v_prev_gross || ' -> ' || p_new_gross || '). Requires Finance verification.',
                    p_actor_email
                );
            END IF;
        END IF;
    END detect_salary_variance;
END pkg_hcm_payroll;
/
