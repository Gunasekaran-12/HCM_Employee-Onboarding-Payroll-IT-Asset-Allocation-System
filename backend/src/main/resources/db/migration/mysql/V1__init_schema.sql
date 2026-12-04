-- ============================================================================
-- Enterprise HCM Platform - Schema Initialization (MySQL 8.0 / Test H2)
-- Version: V1
-- ============================================================================

CREATE TABLE roles (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE permissions (
    id VARCHAR(36) PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    module VARCHAR(50) NOT NULL
);

CREATE TABLE role_permissions (
    role_id VARCHAR(36) NOT NULL,
    permission_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

CREATE TABLE departments (
    id VARCHAR(36) PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    head_name VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE designations (
    id VARCHAR(36) PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    title VARCHAR(120) NOT NULL,
    department_id VARCHAR(36) NOT NULL,
    level_rank INT NOT NULL DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_desig_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE users (
    id VARCHAR(36) PRIMARY KEY,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    phone VARCHAR(30),
    avatar_url VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    account_locked BOOLEAN NOT NULL DEFAULT FALSE,
    locked_until TIMESTAMP NULL,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_roles (
    user_id VARCHAR(36) NOT NULL,
    role_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

CREATE TABLE refresh_tokens (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    family_id VARCHAR(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at TIMESTAMP NULL,
    replaced_by_hash VARCHAR(128),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_agent VARCHAR(255),
    ip_address VARCHAR(64),
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_rt_user ON refresh_tokens(user_id);
CREATE INDEX idx_rt_family ON refresh_tokens(family_id);

CREATE TABLE password_reset_tokens (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE login_history (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36),
    email VARCHAR(150) NOT NULL,
    success BOOLEAN NOT NULL,
    failure_reason VARCHAR(255),
    ip_address VARCHAR(64),
    user_agent VARCHAR(255),
    attempted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_lh_email ON login_history(email);

CREATE TABLE employees (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) UNIQUE,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(30) NOT NULL,
    department_id VARCHAR(36) NOT NULL,
    designation_id VARCHAR(36) NOT NULL,
    reporting_manager_id VARCHAR(36),
    joining_date DATE NOT NULL,
    employment_type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    pan_number VARCHAR(20),
    aadhaar_number VARCHAR(30),
    bank_account_number VARCHAR(40),
    bank_ifsc VARCHAR(20),
    bank_name VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_emp_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_emp_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_emp_desig FOREIGN KEY (designation_id) REFERENCES designations(id),
    CONSTRAINT fk_emp_mgr FOREIGN KEY (reporting_manager_id) REFERENCES employees(id)
);
CREATE INDEX idx_emp_dept ON employees(department_id);
CREATE INDEX idx_emp_status ON employees(status);

CREATE TABLE employee_documents (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    verified_by VARCHAR(150),
    verified_at TIMESTAMP NULL,
    remarks VARCHAR(500),
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_edoc_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE employee_history (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    previous_value VARCHAR(255),
    new_value VARCHAR(255),
    remarks VARCHAR(500),
    changed_by VARCHAR(150) NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_eh_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE onboarding_templates (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    department_id VARCHAR(36),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ot_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE onboarding_records (
    id VARCHAR(36) PRIMARY KEY,
    candidate_name VARCHAR(160) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    department_id VARCHAR(36) NOT NULL,
    designation_id VARCHAR(36) NOT NULL,
    expected_joining_date DATE,
    status VARCHAR(30) NOT NULL,
    progress_percent INT NOT NULL DEFAULT 0,
    notes VARCHAR(1000),
    hr_approval_notes VARCHAR(1000),
    employee_id VARCHAR(36),
    approved_by VARCHAR(150),
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_onb_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_onb_desig FOREIGN KEY (designation_id) REFERENCES designations(id),
    CONSTRAINT fk_onb_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
);

CREATE TABLE onboarding_tasks (
    id VARCHAR(36) PRIMARY KEY,
    onboarding_id VARCHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    assigned_department VARCHAR(80) NOT NULL,
    assigned_user_id VARCHAR(36),
    owner_role VARCHAR(50) NOT NULL,
    due_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_at TIMESTAMP NULL,
    completed_by VARCHAR(150),
    remarks VARCHAR(500),
    required BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_onbt_rec FOREIGN KEY (onboarding_id) REFERENCES onboarding_records(id) ON DELETE CASCADE
);

CREATE TABLE salary_structures (
    id VARCHAR(36) PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    department_id VARCHAR(36),
    basic_percent DECIMAL(5,2) NOT NULL DEFAULT 50.00,
    hra_percent DECIMAL(5,2) NOT NULL DEFAULT 25.00,
    allowance_percent DECIMAL(5,2) NOT NULL DEFAULT 25.00,
    pf_percent DECIMAL(5,2) NOT NULL DEFAULT 12.00,
    professional_tax DECIMAL(19,2) NOT NULL DEFAULT 200.00,
    default_tds_percent DECIMAL(5,2) NOT NULL DEFAULT 10.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ss_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE salary_components (
    id VARCHAR(36) PRIMARY KEY,
    salary_structure_id VARCHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    component_type VARCHAR(20) NOT NULL,
    calculation_type VARCHAR(20) NOT NULL,
    amount_or_percent DECIMAL(19,2) NOT NULL,
    taxable BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_sc_ss FOREIGN KEY (salary_structure_id) REFERENCES salary_structures(id) ON DELETE CASCADE
);

CREATE TABLE employee_salary_history (
    id VARCHAR(36) PRIMARY KEY,
    employee_id VARCHAR(36) NOT NULL,
    salary_structure_id VARCHAR(36),
    basic_salary DECIMAL(19,2) NOT NULL,
    hra DECIMAL(19,2) NOT NULL,
    special_allowance DECIMAL(19,2) NOT NULL,
    conveyance_allowance DECIMAL(19,2) NOT NULL,
    bonus DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    gross_salary DECIMAL(19,2) NOT NULL,
    pf_deduction DECIMAL(19,2) NOT NULL,
    pt_deduction DECIMAL(19,2) NOT NULL,
    tds_deduction DECIMAL(19,2) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    approved_by VARCHAR(150),
    remarks VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_esh_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_esh_ss FOREIGN KEY (salary_structure_id) REFERENCES salary_structures(id)
);

CREATE TABLE payroll_runs (
    id VARCHAR(36) PRIMARY KEY,
    period VARCHAR(7) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL,
    total_employees INT NOT NULL DEFAULT 0,
    total_gross_pay DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    total_deductions DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    total_net_pay DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    notes VARCHAR(500),
    initiated_by VARCHAR(150),
    approved_by VARCHAR(150),
    processed_at TIMESTAMP NULL,
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE payslips (
    id VARCHAR(36) PRIMARY KEY,
    payroll_run_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    employee_code VARCHAR(30) NOT NULL,
    employee_name VARCHAR(160) NOT NULL,
    department_name VARCHAR(100) NOT NULL,
    designation_title VARCHAR(120) NOT NULL,
    bank_account_masked VARCHAR(40),
    period VARCHAR(7) NOT NULL,
    basic_salary DECIMAL(19,2) NOT NULL,
    hra DECIMAL(19,2) NOT NULL,
    special_allowance DECIMAL(19,2) NOT NULL,
    conveyance_allowance DECIMAL(19,2) NOT NULL,
    bonus DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    gross_salary DECIMAL(19,2) NOT NULL,
    provident_fund DECIMAL(19,2) NOT NULL,
    professional_tax DECIMAL(19,2) NOT NULL,
    income_tax_tds DECIMAL(19,2) NOT NULL,
    other_deductions DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    total_deductions DECIMAL(19,2) NOT NULL,
    net_salary DECIMAL(19,2) NOT NULL,
    payment_status VARCHAR(30) NOT NULL,
    paid_on TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_payslip_emp_period UNIQUE (employee_id, period),
    CONSTRAINT fk_ps_run FOREIGN KEY (payroll_run_id) REFERENCES payroll_runs(id) ON DELETE CASCADE,
    CONSTRAINT fk_ps_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
);

CREATE TABLE payroll_earnings (
    id VARCHAR(36) PRIMARY KEY,
    payslip_id VARCHAR(36) NOT NULL,
    component_name VARCHAR(100) NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    CONSTRAINT fk_pe_ps FOREIGN KEY (payslip_id) REFERENCES payslips(id) ON DELETE CASCADE
);

CREATE TABLE payroll_deductions (
    id VARCHAR(36) PRIMARY KEY,
    payslip_id VARCHAR(36) NOT NULL,
    component_name VARCHAR(100) NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    CONSTRAINT fk_pd_ps FOREIGN KEY (payslip_id) REFERENCES payslips(id) ON DELETE CASCADE
);

CREATE TABLE asset_categories (
    id VARCHAR(36) PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE assets (
    id VARCHAR(36) PRIMARY KEY,
    asset_tag VARCHAR(50) NOT NULL UNIQUE,
    serial_number VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    category_id VARCHAR(36) NOT NULL,
    manufacturer VARCHAR(100),
    model VARCHAR(120) NOT NULL,
    specifications VARCHAR(1000),
    location VARCHAR(120),
    purchase_date DATE,
    warranty_expiry DATE,
    purchase_cost DECIMAL(19,2),
    asset_condition VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    allocated_employee_id VARCHAR(36),
    allocated_date DATE,
    expected_return_date DATE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_asset_cat FOREIGN KEY (category_id) REFERENCES asset_categories(id),
    CONSTRAINT fk_asset_emp FOREIGN KEY (allocated_employee_id) REFERENCES employees(id)
);
CREATE INDEX idx_asset_status ON assets(status);

CREATE TABLE asset_allocations (
    id VARCHAR(36) PRIMARY KEY,
    asset_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    allocated_by_user_id VARCHAR(36),
    allocated_date DATE NOT NULL,
    expected_return_date DATE,
    returned_date DATE,
    return_condition VARCHAR(30),
    status VARCHAR(30) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_aa_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE,
    CONSTRAINT fk_aa_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
);

CREATE TABLE asset_maintenance (
    id VARCHAR(36) PRIMARY KEY,
    asset_id VARCHAR(36) NOT NULL,
    issue_description VARCHAR(500) NOT NULL,
    vendor_name VARCHAR(120),
    maintenance_cost DECIMAL(19,2) DEFAULT 0.00,
    started_at DATE NOT NULL,
    completed_at DATE,
    status VARCHAR(30) NOT NULL,
    recorded_by VARCHAR(150) NOT NULL,
    notes VARCHAR(500),
    CONSTRAINT fk_am_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

CREATE TABLE approval_requests (
    id VARCHAR(36) PRIMARY KEY,
    request_type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    requester_id VARCHAR(36),
    requester_name VARCHAR(160) NOT NULL,
    requester_role VARCHAR(50) NOT NULL,
    approver_id VARCHAR(36),
    approver_name VARCHAR(160),
    target_entity_type VARCHAR(60) NOT NULL,
    target_entity_id VARCHAR(36),
    status VARCHAR(30) NOT NULL,
    remarks VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decision_at TIMESTAMP NULL
);
CREATE INDEX idx_ar_status ON approval_requests(status);

CREATE TABLE approval_history (
    id VARCHAR(36) PRIMARY KEY,
    approval_request_id VARCHAR(36) NOT NULL,
    action VARCHAR(30) NOT NULL,
    actor_id VARCHAR(36),
    actor_name VARCHAR(160) NOT NULL,
    actor_role VARCHAR(50) NOT NULL,
    remarks VARCHAR(1000),
    action_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ah_req FOREIGN KEY (approval_request_id) REFERENCES approval_requests(id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36),
    title VARCHAR(200) NOT NULL,
    message VARCHAR(1000),
    type VARCHAR(30) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    link VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE audit_logs (
    id VARCHAR(36) PRIMARY KEY,
    action VARCHAR(80) NOT NULL,
    actor_id VARCHAR(36),
    actor_name VARCHAR(150) NOT NULL,
    actor_role VARCHAR(50),
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(36),
    details VARCHAR(1000),
    ip_address VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
