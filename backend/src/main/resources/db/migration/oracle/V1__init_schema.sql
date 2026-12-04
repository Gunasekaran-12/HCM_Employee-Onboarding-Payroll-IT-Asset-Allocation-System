-- ============================================================================
-- Enterprise HCM Platform - Schema Initialization (Oracle AI Database 26ai)
-- Version: V1
-- ============================================================================

CREATE TABLE roles (
    id VARCHAR2(36) PRIMARY KEY,
    name VARCHAR2(50) NOT NULL UNIQUE,
    description VARCHAR2(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE permissions (
    id VARCHAR2(36) PRIMARY KEY,
    code VARCHAR2(100) NOT NULL UNIQUE,
    description VARCHAR2(255),
    module VARCHAR2(50) NOT NULL
);

CREATE TABLE role_permissions (
    role_id VARCHAR2(36) NOT NULL,
    permission_id VARCHAR2(36) NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

CREATE TABLE departments (
    id VARCHAR2(36) PRIMARY KEY,
    code VARCHAR2(30) NOT NULL UNIQUE,
    name VARCHAR2(100) NOT NULL UNIQUE,
    description VARCHAR2(500),
    head_name VARCHAR2(120),
    active NUMBER(1,0) DEFAULT 1 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE designations (
    id VARCHAR2(36) PRIMARY KEY,
    code VARCHAR2(30) NOT NULL UNIQUE,
    title VARCHAR2(120) NOT NULL,
    department_id VARCHAR2(36) NOT NULL,
    level_rank NUMBER(10,0) DEFAULT 1 NOT NULL,
    active NUMBER(1,0) DEFAULT 1 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_desig_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE users (
    id VARCHAR2(36) PRIMARY KEY,
    email VARCHAR2(150) NOT NULL UNIQUE,
    password_hash VARCHAR2(255) NOT NULL,
    first_name VARCHAR2(80) NOT NULL,
    last_name VARCHAR2(80) NOT NULL,
    phone VARCHAR2(30),
    avatar_url VARCHAR2(500),
    active NUMBER(1,0) DEFAULT 1 NOT NULL,
    account_locked NUMBER(1,0) DEFAULT 0 NOT NULL,
    locked_until TIMESTAMP NULL,
    failed_login_attempts NUMBER(10,0) DEFAULT 0 NOT NULL,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE user_roles (
    user_id VARCHAR2(36) NOT NULL,
    role_id VARCHAR2(36) NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

CREATE TABLE refresh_tokens (
    id VARCHAR2(36) PRIMARY KEY,
    user_id VARCHAR2(36) NOT NULL,
    token_hash VARCHAR2(128) NOT NULL UNIQUE,
    family_id VARCHAR2(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked NUMBER(1,0) DEFAULT 0 NOT NULL,
    revoked_at TIMESTAMP NULL,
    replaced_by_hash VARCHAR2(128),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    user_agent VARCHAR2(255),
    ip_address VARCHAR2(64),
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_rt_user ON refresh_tokens(user_id);
CREATE INDEX idx_rt_family ON refresh_tokens(family_id);

CREATE TABLE password_reset_tokens (
    id VARCHAR2(36) PRIMARY KEY,
    user_id VARCHAR2(36) NOT NULL,
    token_hash VARCHAR2(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used NUMBER(1,0) DEFAULT 0 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE login_history (
    id VARCHAR2(36) PRIMARY KEY,
    user_id VARCHAR2(36),
    email VARCHAR2(150) NOT NULL,
    success NUMBER(1,0) NOT NULL,
    failure_reason VARCHAR2(255),
    ip_address VARCHAR2(64),
    user_agent VARCHAR2(255),
    attempted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE INDEX idx_lh_email ON login_history(email);

CREATE TABLE employees (
    id VARCHAR2(36) PRIMARY KEY,
    user_id VARCHAR2(36) UNIQUE,
    employee_code VARCHAR2(30) NOT NULL UNIQUE,
    first_name VARCHAR2(80) NOT NULL,
    last_name VARCHAR2(80) NOT NULL,
    email VARCHAR2(150) NOT NULL UNIQUE,
    phone VARCHAR2(30) NOT NULL,
    department_id VARCHAR2(36) NOT NULL,
    designation_id VARCHAR2(36) NOT NULL,
    reporting_manager_id VARCHAR2(36),
    joining_date DATE NOT NULL,
    employment_type VARCHAR2(30) NOT NULL,
    status VARCHAR2(30) NOT NULL,
    pan_number VARCHAR2(20),
    aadhaar_number VARCHAR2(30),
    bank_account_number VARCHAR2(40),
    bank_ifsc VARCHAR2(20),
    bank_name VARCHAR2(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_emp_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_emp_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_emp_desig FOREIGN KEY (designation_id) REFERENCES designations(id),
    CONSTRAINT fk_emp_mgr FOREIGN KEY (reporting_manager_id) REFERENCES employees(id)
);
CREATE INDEX idx_emp_dept ON employees(department_id);
CREATE INDEX idx_emp_status ON employees(status);

CREATE TABLE employee_documents (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    document_type VARCHAR2(60) NOT NULL,
    file_name VARCHAR2(255) NOT NULL,
    content_type VARCHAR2(120) NOT NULL,
    file_size NUMBER(19,0) NOT NULL,
    storage_path VARCHAR2(500) NOT NULL,
    verification_status VARCHAR2(30) DEFAULT 'PENDING' NOT NULL,
    verified_by VARCHAR2(150),
    verified_at TIMESTAMP NULL,
    remarks VARCHAR2(500),
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_edoc_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE employee_history (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    event_type VARCHAR2(60) NOT NULL,
    previous_value VARCHAR2(255),
    new_value VARCHAR2(255),
    remarks VARCHAR2(500),
    changed_by VARCHAR2(150) NOT NULL,
    changed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_eh_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE onboarding_templates (
    id VARCHAR2(36) PRIMARY KEY,
    name VARCHAR2(120) NOT NULL UNIQUE,
    department_id VARCHAR2(36),
    active NUMBER(1,0) DEFAULT 1 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_ot_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE onboarding_records (
    id VARCHAR2(36) PRIMARY KEY,
    candidate_name VARCHAR2(160) NOT NULL,
    email VARCHAR2(150) NOT NULL,
    phone VARCHAR2(30) NOT NULL,
    department_id VARCHAR2(36) NOT NULL,
    designation_id VARCHAR2(36) NOT NULL,
    expected_joining_date DATE,
    status VARCHAR2(30) NOT NULL,
    progress_percent NUMBER(10,0) DEFAULT 0 NOT NULL,
    notes VARCHAR2(1000),
    hr_approval_notes VARCHAR2(1000),
    employee_id VARCHAR2(36),
    approved_by VARCHAR2(150),
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_onb_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_onb_desig FOREIGN KEY (designation_id) REFERENCES designations(id),
    CONSTRAINT fk_onb_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
);

CREATE TABLE onboarding_tasks (
    id VARCHAR2(36) PRIMARY KEY,
    onboarding_id VARCHAR2(36) NOT NULL,
    title VARCHAR2(200) NOT NULL,
    description VARCHAR2(500),
    assigned_department VARCHAR2(80) NOT NULL,
    assigned_user_id VARCHAR2(36),
    owner_role VARCHAR2(50) NOT NULL,
    due_date DATE,
    status VARCHAR2(30) DEFAULT 'PENDING' NOT NULL,
    is_completed NUMBER(1,0) DEFAULT 0 NOT NULL,
    completed_at TIMESTAMP NULL,
    completed_by VARCHAR2(150),
    remarks VARCHAR2(500),
    required NUMBER(1,0) DEFAULT 1 NOT NULL,
    CONSTRAINT fk_onbt_rec FOREIGN KEY (onboarding_id) REFERENCES onboarding_records(id) ON DELETE CASCADE
);

CREATE TABLE salary_structures (
    id VARCHAR2(36) PRIMARY KEY,
    code VARCHAR2(40) NOT NULL UNIQUE,
    name VARCHAR2(120) NOT NULL,
    description VARCHAR2(500),
    department_id VARCHAR2(36),
    basic_percent NUMBER(5,2) DEFAULT 50.00 NOT NULL,
    hra_percent NUMBER(5,2) DEFAULT 25.00 NOT NULL,
    allowance_percent NUMBER(5,2) DEFAULT 25.00 NOT NULL,
    pf_percent NUMBER(5,2) DEFAULT 12.00 NOT NULL,
    professional_tax NUMBER(19,2) DEFAULT 200.00 NOT NULL,
    default_tds_percent NUMBER(5,2) DEFAULT 10.00 NOT NULL,
    active NUMBER(1,0) DEFAULT 1 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_ss_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE salary_components (
    id VARCHAR2(36) PRIMARY KEY,
    salary_structure_id VARCHAR2(36) NOT NULL,
    name VARCHAR2(100) NOT NULL,
    component_type VARCHAR2(20) NOT NULL,
    calculation_type VARCHAR2(20) NOT NULL,
    amount_or_percent NUMBER(19,2) NOT NULL,
    taxable NUMBER(1,0) DEFAULT 1 NOT NULL,
    active NUMBER(1,0) DEFAULT 1 NOT NULL,
    CONSTRAINT fk_sc_ss FOREIGN KEY (salary_structure_id) REFERENCES salary_structures(id) ON DELETE CASCADE
);

CREATE TABLE employee_salary_history (
    id VARCHAR2(36) PRIMARY KEY,
    employee_id VARCHAR2(36) NOT NULL,
    salary_structure_id VARCHAR2(36),
    basic_salary NUMBER(19,2) NOT NULL,
    hra NUMBER(19,2) NOT NULL,
    special_allowance NUMBER(19,2) NOT NULL,
    conveyance_allowance NUMBER(19,2) NOT NULL,
    bonus NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    gross_salary NUMBER(19,2) NOT NULL,
    pf_deduction NUMBER(19,2) NOT NULL,
    pt_deduction NUMBER(19,2) NOT NULL,
    tds_deduction NUMBER(19,2) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    approved_by VARCHAR2(150),
    remarks VARCHAR2(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_esh_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_esh_ss FOREIGN KEY (salary_structure_id) REFERENCES salary_structures(id)
);

CREATE TABLE payroll_runs (
    id VARCHAR2(36) PRIMARY KEY,
    period VARCHAR2(7) NOT NULL UNIQUE,
    status VARCHAR2(30) NOT NULL,
    total_employees NUMBER(10,0) DEFAULT 0 NOT NULL,
    total_gross_pay NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    total_deductions NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    total_net_pay NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    notes VARCHAR2(500),
    initiated_by VARCHAR2(150),
    approved_by VARCHAR2(150),
    processed_at TIMESTAMP NULL,
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE payslips (
    id VARCHAR2(36) PRIMARY KEY,
    payroll_run_id VARCHAR2(36) NOT NULL,
    employee_id VARCHAR2(36) NOT NULL,
    employee_code VARCHAR2(30) NOT NULL,
    employee_name VARCHAR2(160) NOT NULL,
    department_name VARCHAR2(100) NOT NULL,
    designation_title VARCHAR2(120) NOT NULL,
    bank_account_masked VARCHAR2(40),
    period VARCHAR2(7) NOT NULL,
    basic_salary NUMBER(19,2) NOT NULL,
    hra NUMBER(19,2) NOT NULL,
    special_allowance NUMBER(19,2) NOT NULL,
    conveyance_allowance NUMBER(19,2) NOT NULL,
    bonus NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    gross_salary NUMBER(19,2) NOT NULL,
    provident_fund NUMBER(19,2) NOT NULL,
    professional_tax NUMBER(19,2) NOT NULL,
    income_tax_tds NUMBER(19,2) NOT NULL,
    other_deductions NUMBER(19,2) DEFAULT 0.00 NOT NULL,
    total_deductions NUMBER(19,2) NOT NULL,
    net_salary NUMBER(19,2) NOT NULL,
    payment_status VARCHAR2(30) NOT NULL,
    paid_on TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_payslip_emp_period UNIQUE (employee_id, period),
    CONSTRAINT fk_ps_run FOREIGN KEY (payroll_run_id) REFERENCES payroll_runs(id) ON DELETE CASCADE,
    CONSTRAINT fk_ps_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
);

CREATE TABLE payroll_earnings (
    id VARCHAR2(36) PRIMARY KEY,
    payslip_id VARCHAR2(36) NOT NULL,
    component_name VARCHAR2(100) NOT NULL,
    amount NUMBER(19,2) NOT NULL,
    CONSTRAINT fk_pe_ps FOREIGN KEY (payslip_id) REFERENCES payslips(id) ON DELETE CASCADE
);

CREATE TABLE payroll_deductions (
    id VARCHAR2(36) PRIMARY KEY,
    payslip_id VARCHAR2(36) NOT NULL,
    component_name VARCHAR2(100) NOT NULL,
    amount NUMBER(19,2) NOT NULL,
    CONSTRAINT fk_pd_ps FOREIGN KEY (payslip_id) REFERENCES payslips(id) ON DELETE CASCADE
);

CREATE TABLE asset_categories (
    id VARCHAR2(36) PRIMARY KEY,
    code VARCHAR2(40) NOT NULL UNIQUE,
    name VARCHAR2(100) NOT NULL UNIQUE,
    description VARCHAR2(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE assets (
    id VARCHAR2(36) PRIMARY KEY,
    asset_tag VARCHAR2(50) NOT NULL UNIQUE,
    serial_number VARCHAR2(100) NOT NULL UNIQUE,
    name VARCHAR2(150) NOT NULL,
    category_id VARCHAR2(36) NOT NULL,
    manufacturer VARCHAR2(100),
    model VARCHAR2(120) NOT NULL,
    specifications VARCHAR2(1000),
    location VARCHAR2(120),
    purchase_date DATE,
    warranty_expiry DATE,
    purchase_cost NUMBER(19,2),
    asset_condition VARCHAR2(30) NOT NULL,
    status VARCHAR2(30) NOT NULL,
    allocated_employee_id VARCHAR2(36),
    allocated_date DATE,
    expected_return_date DATE,
    version NUMBER(19,0) DEFAULT 0 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_asset_cat FOREIGN KEY (category_id) REFERENCES asset_categories(id),
    CONSTRAINT fk_asset_emp FOREIGN KEY (allocated_employee_id) REFERENCES employees(id)
);
CREATE INDEX idx_asset_status ON assets(status);

CREATE TABLE asset_allocations (
    id VARCHAR2(36) PRIMARY KEY,
    asset_id VARCHAR2(36) NOT NULL,
    employee_id VARCHAR2(36) NOT NULL,
    allocated_by_user_id VARCHAR2(36),
    allocated_date DATE NOT NULL,
    expected_return_date DATE,
    returned_date DATE,
    return_condition VARCHAR2(30),
    status VARCHAR2(30) NOT NULL,
    notes VARCHAR2(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_aa_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE,
    CONSTRAINT fk_aa_emp FOREIGN KEY (employee_id) REFERENCES employees(id)
);

CREATE TABLE asset_maintenance (
    id VARCHAR2(36) PRIMARY KEY,
    asset_id VARCHAR2(36) NOT NULL,
    issue_description VARCHAR2(500) NOT NULL,
    vendor_name VARCHAR2(120),
    maintenance_cost NUMBER(19,2) DEFAULT 0.00,
    started_at DATE NOT NULL,
    completed_at DATE,
    status VARCHAR2(30) NOT NULL,
    recorded_by VARCHAR2(150) NOT NULL,
    notes VARCHAR2(500),
    CONSTRAINT fk_am_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

CREATE TABLE approval_requests (
    id VARCHAR2(36) PRIMARY KEY,
    request_type VARCHAR2(50) NOT NULL,
    title VARCHAR2(200) NOT NULL,
    description VARCHAR2(1000),
    requester_id VARCHAR2(36),
    requester_name VARCHAR2(160) NOT NULL,
    requester_role VARCHAR2(50) NOT NULL,
    approver_id VARCHAR2(36),
    approver_name VARCHAR2(160),
    target_entity_type VARCHAR2(60) NOT NULL,
    target_entity_id VARCHAR2(36),
    status VARCHAR2(30) NOT NULL,
    remarks VARCHAR2(1000),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    decision_at TIMESTAMP NULL
);
CREATE INDEX idx_ar_status ON approval_requests(status);

CREATE TABLE approval_history (
    id VARCHAR2(36) PRIMARY KEY,
    approval_request_id VARCHAR2(36) NOT NULL,
    action VARCHAR2(30) NOT NULL,
    actor_id VARCHAR2(36),
    actor_name VARCHAR2(160) NOT NULL,
    actor_role VARCHAR2(50) NOT NULL,
    remarks VARCHAR2(1000),
    action_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_ah_req FOREIGN KEY (approval_request_id) REFERENCES approval_requests(id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    id VARCHAR2(36) PRIMARY KEY,
    user_id VARCHAR2(36),
    title VARCHAR2(200) NOT NULL,
    message VARCHAR2(1000),
    type VARCHAR2(30) NOT NULL,
    is_read NUMBER(1,0) DEFAULT 0 NOT NULL,
    link VARCHAR2(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE audit_logs (
    id VARCHAR2(36) PRIMARY KEY,
    action VARCHAR2(80) NOT NULL,
    actor_id VARCHAR2(36),
    actor_name VARCHAR2(150) NOT NULL,
    actor_role VARCHAR2(50),
    entity_type VARCHAR2(60) NOT NULL,
    entity_id VARCHAR2(36),
    details VARCHAR2(1000),
    ip_address VARCHAR2(64),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
