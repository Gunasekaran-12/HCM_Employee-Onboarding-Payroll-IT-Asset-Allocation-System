-- ============================================================================
-- Enterprise HCM Platform - Intelligence Engines, Lifecycle & Outbox (Oracle)
-- Version: V3
-- ============================================================================

ALTER TABLE audit_logs ADD (
    correlation_id VARCHAR2(64) NULL,
    previous_value VARCHAR2(1000) NULL,
    new_value VARCHAR2(1000) NULL,
    reason VARCHAR2(500) NULL,
    checksum_sha256 VARCHAR2(64) NULL,
    prev_checksum_sha256 VARCHAR2(64) NULL
);
CREATE INDEX idx_audit_corr ON audit_logs(correlation_id);

ALTER TABLE onboarding_tasks ADD (
    sla_due_at TIMESTAMP NULL,
    is_blocked NUMBER(1,0) DEFAULT 0 NOT NULL,
    blocking_reason VARCHAR2(500) NULL
);

CREATE TABLE employee_transfers (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    change_type VARCHAR2(40) NOT NULL,
    from_department_id VARCHAR2(36) NOT NULL,
    to_department_id VARCHAR2(36) NOT NULL,
    from_designation_id VARCHAR2(36) NOT NULL,
    to_designation_id VARCHAR2(36) NOT NULL,
    effective_date DATE NOT NULL,
    reason VARCHAR2(500) NOT NULL,
    status VARCHAR2(30) DEFAULT 'PENDING' NOT NULL,
    requested_by VARCHAR2(150) NOT NULL,
    approved_by VARCHAR2(150),
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_et_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_et_fdept FOREIGN KEY (from_department_id) REFERENCES departments(id),
    CONSTRAINT fk_et_tdept FOREIGN KEY (to_department_id) REFERENCES departments(id),
    CONSTRAINT fk_et_fdesig FOREIGN KEY (from_designation_id) REFERENCES designations(id),
    CONSTRAINT fk_et_tdesig FOREIGN KEY (to_designation_id) REFERENCES designations(id)
);

CREATE TABLE employee_exits (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    exit_type VARCHAR2(40) NOT NULL,
    resignation_date DATE NOT NULL,
    last_working_day DATE NOT NULL,
    reason VARCHAR2(500) NOT NULL,
    status VARCHAR2(30) DEFAULT 'INITIATED' NOT NULL,
    asset_clearance_status VARCHAR2(30) DEFAULT 'PENDING' NOT NULL,
    clearance_exception_reason VARCHAR2(500),
    initiated_by VARCHAR2(150) NOT NULL,
    approved_by VARCHAR2(150),
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_ex_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE lifecycle_stages (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36),
    onboarding_id VARCHAR2(36),
    stage_code VARCHAR2(40) NOT NULL,
    stage_status VARCHAR2(30) NOT NULL,
    readiness_score NUMBER(10,0) DEFAULT 0 NOT NULL,
    blocking_department VARCHAR2(80),
    blocking_reason VARCHAR2(500),
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    completed_at TIMESTAMP NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_ls_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_ls_onb FOREIGN KEY (onboarding_id) REFERENCES onboarding_records(id) ON DELETE CASCADE
);

CREATE TABLE lifecycle_task_dependencies (
    id VARCHAR2(36) PRIMARY KEY,
    task_id VARCHAR2(36) NOT NULL,
    depends_on_task_id VARCHAR2(36) NOT NULL,
    CONSTRAINT uk_ltd_pair UNIQUE (task_id, depends_on_task_id),
    CONSTRAINT fk_ltd_task FOREIGN KEY (task_id) REFERENCES onboarding_tasks(id) ON DELETE CASCADE,
    CONSTRAINT fk_ltd_dep FOREIGN KEY (depends_on_task_id) REFERENCES onboarding_tasks(id) ON DELETE CASCADE
);

CREATE TABLE payroll_variance_alerts (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    payroll_run_id VARCHAR2(36),
    period VARCHAR2(7) NOT NULL,
    alert_type VARCHAR2(50) NOT NULL,
    severity VARCHAR2(20) NOT NULL,
    previous_amount NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    new_amount NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    variance_percent NUMBER(7,2) DEFAULT 0.00 NOT NULL,
    explanation VARCHAR2(1000) NOT NULL,
    modified_by VARCHAR2(150),
    approval_status VARCHAR2(30) DEFAULT 'PENDING_FINANCE_REVIEW' NOT NULL,
    acknowledged NUMBER(1,0) DEFAULT 0 NOT NULL,
    acknowledged_by VARCHAR2(150),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_pva_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_pva_run FOREIGN KEY (payroll_run_id) REFERENCES payroll_runs(id) ON DELETE CASCADE
);

CREATE TABLE payroll_simulations (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    base_period VARCHAR2(7),
    proposed_basic NUMBER(19,2) NOT NULL,
    proposed_hra NUMBER(19,2) NOT NULL,
    proposed_allowances NUMBER(19,2) NOT NULL,
    proposed_bonus NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    proposed_pf NUMBER(19,2) NOT NULL,
    proposed_pt NUMBER(19,2) NOT NULL,
    proposed_tds NUMBER(19,2) NOT NULL,
    current_gross NUMBER(19,2) NOT NULL,
    simulated_gross NUMBER(19,2) NOT NULL,
    current_net NUMBER(19,2) NOT NULL,
    simulated_net NUMBER(19,2) NOT NULL,
    delta_net NUMBER(19,2) NOT NULL,
    variance_percent NUMBER(7,2) NOT NULL,
    explanation VARCHAR2(1000) NOT NULL,
    simulated_by VARCHAR2(150) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_psim_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE asset_depreciation_ledger (
    id VARCHAR2(36) PRIMARY KEY,
    asset_id VARCHAR2(36) NOT NULL UNIQUE,
    useful_life_months NUMBER(10,0) DEFAULT 36 NOT NULL,
    salvage_value NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    purchase_cost NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    monthly_depreciation NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    accumulated_depreciation NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    current_book_value NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    last_calculated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_adl_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

CREATE TABLE asset_exit_recoveries (
    id VARCHAR2(36) PRIMARY KEY,
    exit_id VARCHAR2(36) NOT NULL,
    employee_id VARCHAR2(36) NOT NULL,
    asset_id VARCHAR2(36) NOT NULL,
    recovery_status VARCHAR2(30) DEFAULT 'PENDING_RETURN' NOT NULL,
    condition_notes VARCHAR2(500),
    verified_by VARCHAR2(150),
    verified_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_aer_exit_asset UNIQUE (exit_id, asset_id),
    CONSTRAINT fk_aer_exit FOREIGN KEY (exit_id) REFERENCES employee_exits(id) ON DELETE CASCADE,
    CONSTRAINT fk_aer_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_aer_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

CREATE TABLE skills_catalog (
    id VARCHAR2(36) PRIMARY KEY,
    code VARCHAR2(40) NOT NULL UNIQUE,
    name VARCHAR2(120) NOT NULL UNIQUE,
    category VARCHAR2(40) NOT NULL,
    description VARCHAR2(500)
);

CREATE TABLE employee_skills (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    skill_id VARCHAR2(36) NOT NULL,
    proficiency_level VARCHAR2(20) NOT NULL,
    years_experience NUMBER(4,1) DEFAULT 0.0 NOT NULL,
    target_interest NUMBER(1,0) DEFAULT 0 NOT NULL,
    last_assessed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_es_emp_skill UNIQUE (employee_id, skill_id),
    CONSTRAINT fk_es_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_es_skill FOREIGN KEY (skill_id) REFERENCES skills_catalog(id) ON DELETE CASCADE
);

CREATE TABLE employee_certifications (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    title VARCHAR2(160) NOT NULL,
    issuing_org VARCHAR2(120) NOT NULL,
    credential_id VARCHAR2(80),
    issued_date DATE NOT NULL,
    expiry_date DATE,
    verified NUMBER(1,0) DEFAULT 0 NOT NULL,
    CONSTRAINT fk_ec_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE internal_opportunities (
    id VARCHAR2(36) PRIMARY KEY,
    title VARCHAR2(160) NOT NULL,
    department_id VARCHAR2(36) NOT NULL,
    target_role VARCHAR2(120) NOT NULL,
    description VARCHAR2(1000) NOT NULL,
    learning_path_summary VARCHAR2(1000) NOT NULL,
    active NUMBER(1,0) DEFAULT 1 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_io_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE opportunity_required_skills (
    opportunity_id VARCHAR2(36) NOT NULL,
    skill_id VARCHAR2(36) NOT NULL,
    required_level VARCHAR2(20) NOT NULL,
    PRIMARY KEY (opportunity_id, skill_id),
    CONSTRAINT fk_ors_opp FOREIGN KEY (opportunity_id) REFERENCES internal_opportunities(id) ON DELETE CASCADE,
    CONSTRAINT fk_ors_skill FOREIGN KEY (skill_id) REFERENCES skills_catalog(id) ON DELETE CASCADE
);

CREATE TABLE domain_events_outbox (
    id VARCHAR2(36) PRIMARY KEY,
    event_type VARCHAR2(80) NOT NULL,
    aggregate_type VARCHAR2(60) NOT NULL,
    aggregate_id VARCHAR2(36) NOT NULL,
    idempotency_key VARCHAR2(120) NOT NULL UNIQUE,
    correlation_id VARCHAR2(64),
    payload_json VARCHAR2(4000) NOT NULL,
    status VARCHAR2(20) DEFAULT 'PENDING' NOT NULL,
    retry_count NUMBER(10,0) DEFAULT 0 NOT NULL,
    max_retries NUMBER(10,0) DEFAULT 3 NOT NULL,
    next_attempt_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    last_error VARCHAR2(1000),
    processed_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE INDEX idx_outbox_status ON domain_events_outbox(status, next_attempt_at);

INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-java', 'JAVA', 'Java 21 LTS', 'BACKEND', 'Enterprise Java architecture, concurrency, JVM tuning');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-spring', 'SPRING_BOOT', 'Spring Boot & Security', 'BACKEND', 'Spring Boot 3, Spring Security, JPA/Hibernate');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-oracle-sql', 'ORACLE_SQL', 'Oracle SQL & PL/SQL', 'ORACLE', 'Oracle 23ai/26ai, PL/SQL packages, query tuning');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-oracle-forms', 'ORACLE_FORMS', 'Oracle Forms 12c/14c', 'ORACLE', 'Fusion Middleware Forms Services, JDAPI, WebLogic');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-oci', 'OCI_CLOUD', 'Oracle Cloud Infrastructure (OCI)', 'CLOUD', 'OCI networking, Compute, Kubernetes OKE, IAM');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-docker', 'DOCKER_K8S', 'Docker & Kubernetes', 'CLOUD', 'Container orchestration, CI/CD, observability');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-mysql', 'MYSQL', 'MySQL 8.0 Administration', 'DATABASE', 'InnoDB tuning, indexing, Flyway schema management');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-react', 'REACT_TS', 'React & TypeScript', 'FRONTEND', 'Enterprise React, strict TypeScript, Tailwind CSS');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-sec', 'APPSEC', 'Application Security & IAM', 'SECURITY', 'JWT rotation, OAuth2/OIDC, OWASP hardening');
INSERT INTO skills_catalog (id, code, name, category, description) VALUES ('sk-finops', 'PAYROLL_COMP', 'Statutory Payroll & Compliance', 'LEADERSHIP', 'Tax/PF rules, BigDecimal financial auditing');
