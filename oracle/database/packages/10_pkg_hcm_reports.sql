-- ============================================================================
-- PKG_HCM_REPORTS : Analytical Ref-Cursors for Oracle Forms & Reports
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_reports AS
    PROCEDURE get_department_headcount_rc(p_cursor OUT SYS_REFCURSOR);
    PROCEDURE get_monthly_payroll_spend_rc(p_cursor OUT SYS_REFCURSOR);
    PROCEDURE get_asset_utilization_rc(p_cursor OUT SYS_REFCURSOR);
END pkg_hcm_reports;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_reports AS
    PROCEDURE get_department_headcount_rc(p_cursor OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cursor FOR
            SELECT d.code AS dept_code,
                   d.name AS dept_name,
                   COUNT(e.id) AS total_employees,
                   SUM(CASE WHEN e.status = 'ACTIVE' THEN 1 ELSE 0 END) AS active_employees
              FROM departments d
              LEFT JOIN employees e ON e.department_id = d.id
             GROUP BY d.code, d.name
             ORDER BY d.name;
    END get_department_headcount_rc;

    PROCEDURE get_monthly_payroll_spend_rc(p_cursor OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cursor FOR
            SELECT period, status, total_employees, total_gross_pay, total_deductions, total_net_pay
              FROM payroll_runs
             ORDER BY period DESC;
    END get_monthly_payroll_spend_rc;

    PROCEDURE get_asset_utilization_rc(p_cursor OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cursor FOR
            SELECT c.name AS category_name,
                   a.status,
                   COUNT(a.id) AS asset_count,
                   NVL(SUM(a.purchase_cost), 0) AS total_cost
              FROM assets a
              JOIN asset_categories c ON c.id = a.category_id
             GROUP BY c.name, a.status
             ORDER BY c.name, a.status;
    END get_asset_utilization_rc;
END pkg_hcm_reports;
/
