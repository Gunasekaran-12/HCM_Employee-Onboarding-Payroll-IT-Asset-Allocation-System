-- ============================================================================
-- Performance & Composite Indexes for Oracle Optimizer
-- ============================================================================

CREATE INDEX idx_emp_email_upper ON employees(UPPER(email));
CREATE INDEX idx_emp_code ON employees(employee_code);
CREATE INDEX idx_esh_emp_eff ON employee_salary_history(employee_id, effective_from DESC);
CREATE INDEX idx_payslip_period ON payslips(period, payment_status);
CREATE INDEX idx_aa_asset_status ON asset_allocations(asset_id, status);
CREATE INDEX idx_aer_exit ON asset_exit_recoveries(exit_id, recovery_status);
CREATE INDEX idx_pva_period ON payroll_variance_alerts(period, acknowledged);
CREATE INDEX idx_es_emp_prof ON employee_skills(employee_id, proficiency_level);
