-- ============================================================================
-- Enterprise HCM Platform - Intelligence Engines, Lifecycle & Outbox (MySQL 8)
-- Version: V3
-- ============================================================================

ALTER TABLE audit_logs ADD COLUMN correlation_id VARCHAR(64) NULL;
ALTER TABLE audit_logs ADD COLUMN previous_value VARCHAR(1000) NULL;
ALTER TABLE audit_logs ADD COLUMN new_value VARCHAR(1000) NULL;
ALTER TABLE audit_logs ADD COLUMN reason VARCHAR(500) NULL;
ALTER TABLE audit_logs ADD COLUMN checksum_sha256 VARCHAR(64) NULL;
ALTER TABLE audit_logs ADD COLUMN prev_checksum_sha256 VARCHAR(64) NULL;
CREATE INDEX idx_audit_corr ON audit_logs(correlation_id);

ALTER TABLE onboarding_tasks ADD COLUMN sla_due_at TIMESTAMP NULL;
ALTER TABLE onboarding_tasks ADD COLUMN is_blocked BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE onboarding_tasks ADD COLUMN blocking_reason VARCHAR(500) NULL;

CREATE TABLE employee_transfers (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    change_type VARCHAR(40) NOT NULL,
    from_department_id VARCHAR(36) NOT NULL,
    to_department_id VARCHAR(36) NOT NULL,
    from_designation_id VARCHAR(36) NOT NULL,
    to_designation_id VARCHAR(36) NOT NULL,
    effective_date DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    requested_by VARCHAR(150) NOT NULL,
    approved_by VARCHAR(150),
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_et_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_et_fdept FOREIGN KEY (from_department_id) REFERENCES departments(id),
    CONSTRAINT fk_et_tdept FOREIGN KEY (to_department_id) REFERENCES departments(id),
    CONSTRAINT fk_et_fdesig FOREIGN KEY (from_designation_id) REFERENCES designations(id),
    CONSTRAINT fk_et_tdesig FOREIGN KEY (to_designation_id) REFERENCES designations(id)
);

CREATE TABLE employee_exits (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    exit_type VARCHAR(40) NOT NULL,
    resignation_date DATE NOT NULL,
    last_working_day DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'INITIATED',
    asset_clearance_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    clearance_exception_reason VARCHAR(500),
    initiated_by VARCHAR(150) NOT NULL,
    approved_by VARCHAR(150),
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ex_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE lifecycle_stages (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36),
    onboarding_id VARCHAR(36),
    stage_code VARCHAR(40) NOT NULL,
    stage_status VARCHAR(30) NOT NULL,
    readiness_score INT NOT NULL DEFAULT 0,
    blocking_department VARCHAR(80),
    blocking_reason VARCHAR(500),
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ls_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_ls_onb FOREIGN KEY (onboarding_id) REFERENCES onboarding_records(id) ON DELETE CASCADE
);

CREATE TABLE lifecycle_task_dependencies (
    id VARCHAR(36) PRIMARY KEY,
    task_id VARCHAR(36) NOT NULL,
    depends_on_task_id VARCHAR(36) NOT NULL,
    CONSTRAINT uk_ltd_pair UNIQUE (task_id, depends_on_task_id),
    CONSTRAINT fk_ltd_task FOREIGN KEY (task_id) REFERENCES onboarding_tasks(id) ON DELETE CASCADE,
    CONSTRAINT fk_ltd_dep FOREIGN KEY (depends_on_task_id) REFERENCES onboarding_tasks(id) ON DELETE CASCADE
);

CREATE TABLE payroll_variance_alerts (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    payroll_run_id VARCHAR(36),
    period VARCHAR(7) NOT NULL,
    alert_type VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    previous_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    new_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    variance_percent DECIMAL(7,2) NOT NULL DEFAULT 0.00,
    explanation VARCHAR(1000) NOT NULL,
    modified_by VARCHAR(150),
    approval_status VARCHAR(30) NOT NULL DEFAULT 'PENDING_FINANCE_REVIEW',
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_by VARCHAR(150),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pva_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_pva_run FOREIGN KEY (payroll_run_id) REFERENCES payroll_runs(id) ON DELETE CASCADE
);

CREATE TABLE payroll_simulations (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    base_period VARCHAR(7),
    proposed_basic DECIMAL(19,2) NOT NULL,
    proposed_hra DECIMAL(19,2) NOT NULL,
    proposed_allowances DECIMAL(19,2) NOT NULL,
    proposed_bonus DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    proposed_pf DECIMAL(19,2) NOT NULL,
    proposed_pt DECIMAL(19,2) NOT NULL,
    proposed_tds DECIMAL(19,2) NOT NULL,
    current_gross DECIMAL(19,2) NOT NULL,
    simulated_gross DECIMAL(19,2) NOT NULL,
    current_net DECIMAL(19,2) NOT NULL,
    simulated_net DECIMAL(19,2) NOT NULL,
    delta_net DECIMAL(19,2) NOT NULL,
    variance_percent DECIMAL(7,2) NOT NULL,
    explanation VARCHAR(1000) NOT NULL,
    simulated_by VARCHAR(150) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_psim_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE asset_depreciation_ledger (
    id VARCHAR(36) PRIMARY KEY,
    asset_id VARCHAR(36) NOT NULL UNIQUE,
    useful_life_months INT NOT NULL DEFAULT 36,
    salvage_value DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    purchase_cost DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    monthly_depreciation DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    accumulated_depreciation DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    current_book_value DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    last_calculated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_adl_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

CREATE TABLE asset_exit_recoveries (
    id VARCHAR(36) PRIMARY KEY,
    exit_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    asset_id VARCHAR(36) NOT NULL,
    recovery_status VARCHAR(30) NOT NULL DEFAULT 'PENDING_RETURN',
    condition_notes VARCHAR(500),
    verified_by VARCHAR(150),
    verified_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_aer_exit_asset UNIQUE (exit_id, asset_id),
    CONSTRAINT fk_aer_exit FOREIGN KEY (exit_id) REFERENCES employee_exits(id) ON DELETE CASCADE,
    CONSTRAINT fk_aer_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_aer_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

CREATE TABLE skills_catalog (
    id VARCHAR(36) PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL UNIQUE,
    category VARCHAR(40) NOT NULL,
    description VARCHAR(500)
);

CREATE TABLE employee_skills (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    skill_id VARCHAR(36) NOT NULL,
    proficiency_level VARCHAR(20) NOT NULL,
    years_experience DECIMAL(4,1) NOT NULL DEFAULT 0.0,
    target_interest BOOLEAN NOT NULL DEFAULT FALSE,
    last_assessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_es_emp_skill UNIQUE (employee_id, skill_id),
    CONSTRAINT fk_es_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_es_skill FOREIGN KEY (skill_id) REFERENCES skills_catalog(id) ON DELETE CASCADE
);

CREATE TABLE employee_certifications (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    title VARCHAR(160) NOT NULL,
    issuing_org VARCHAR(120) NOT NULL,
    credential_id VARCHAR(80),
    issued_date DATE NOT NULL,
    expiry_date DATE,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_ec_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE internal_opportunities (
    id VARCHAR(36) PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    department_id VARCHAR(36) NOT NULL,
    target_role VARCHAR(120) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    learning_path_summary VARCHAR(1000) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_io_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE opportunity_required_skills (
    opportunity_id VARCHAR(36) NOT NULL,
    skill_id VARCHAR(36) NOT NULL,
    required_level VARCHAR(20) NOT NULL,
    PRIMARY KEY (opportunity_id, skill_id),
    CONSTRAINT fk_ors_opp FOREIGN KEY (opportunity_id) REFERENCES internal_opportunities(id) ON DELETE CASCADE,
    CONSTRAINT fk_ors_skill FOREIGN KEY (skill_id) REFERENCES skills_catalog(id) ON DELETE CASCADE
);

CREATE TABLE domain_events_outbox (
    id VARCHAR(36) PRIMARY KEY,
    event_type VARCHAR(80) NOT NULL,
    aggregate_type VARCHAR(60) NOT NULL,
    aggregate_id VARCHAR(36) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    correlation_id VARCHAR(64),
    payload_json VARCHAR(4000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 3,
    next_attempt_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error VARCHAR(1000),
    processed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_outbox_status ON domain_events_outbox(status, next_attempt_at);

INSERT INTO skills_catalog (id, code, name, category, description) VALUES
('sk-java', 'JAVA', 'Java 21 LTS', 'BACKEND', 'Enterprise Java architecture, concurrency, JVM tuning'),
('sk-spring', 'SPRING_BOOT', 'Spring Boot & Security', 'BACKEND', 'Spring Boot 3, Spring Security, JPA/Hibernate'),
('sk-oracle-sql', 'ORACLE_SQL', 'Oracle SQL & PL/SQL', 'ORACLE', 'Oracle 23ai/26ai, PL/SQL packages, query tuning'),
('sk-oracle-forms', 'ORACLE_FORMS', 'Oracle Forms 12c/14c', 'ORACLE', 'Fusion Middleware Forms Services, JDAPI, WebLogic'),
('sk-oci', 'OCI_CLOUD', 'Oracle Cloud Infrastructure (OCI)', 'CLOUD', 'OCI networking, Compute, Kubernetes OKE, IAM'),
('sk-docker', 'DOCKER_K8S', 'Docker & Kubernetes', 'CLOUD', 'Container orchestration, CI/CD, observability'),
('sk-mysql', 'MYSQL', 'MySQL 8.0 Administration', 'DATABASE', 'InnoDB tuning, indexing, Flyway schema management'),
('sk-react', 'REACT_TS', 'React & TypeScript', 'FRONTEND', 'Enterprise React, strict TypeScript, Tailwind CSS'),
('sk-sec', 'APPSEC', 'Application Security & IAM', 'SECURITY', 'JWT rotation, OAuth2/OIDC, OWASP hardening'),
('sk-finops', 'PAYROLL_COMP', 'Statutory Payroll & Compliance', 'LEADERSHIP', 'Tax/PF rules, BigDecimal financial auditing');
