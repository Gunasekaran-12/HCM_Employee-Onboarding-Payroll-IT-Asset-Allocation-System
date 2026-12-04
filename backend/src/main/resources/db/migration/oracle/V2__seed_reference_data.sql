-- ============================================================================
-- Enterprise HCM Platform - Reference Data Seed (Oracle AI Database 26ai)
-- Version: V2
-- ============================================================================

INSERT INTO roles (id, name, description) VALUES ('role-super-admin', 'SUPER_ADMIN', 'Full enterprise administration, user/role management, system governance');
INSERT INTO roles (id, name, description) VALUES ('role-hr-admin', 'HR_ADMIN', 'Full employee lifecycle, onboarding administration, document verification');
INSERT INTO roles (id, name, description) VALUES ('role-hr-mgr', 'HR_MANAGER', 'Approve onboarding and workforce lifecycle actions');
INSERT INTO roles (id, name, description) VALUES ('role-fin-admin', 'FINANCE_ADMIN', 'Configure salary structures, process and manage payroll');
INSERT INTO roles (id, name, description) VALUES ('role-fin-mgr', 'FINANCE_MANAGER', 'Review and approve payroll disbursements');
INSERT INTO roles (id, name, description) VALUES ('role-it-admin', 'IT_ADMIN', 'Full IT hardware/software inventory and maintenance governance');
INSERT INTO roles (id, name, description) VALUES ('role-it-supp', 'IT_SUPPORT', 'Allocate, return, and service company IT assets');
INSERT INTO roles (id, name, description) VALUES ('role-emp', 'EMPLOYEE', 'Self-service profile, payslips, documents, and assigned assets');

INSERT INTO permissions (id, code, description, module) VALUES ('perm-user-manage', 'USER_MANAGE', 'Create, lock, unlock, and assign roles to users', 'AUTH');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-emp-read', 'EMPLOYEE_READ', 'View employee directory and profiles', 'EMPLOYEE');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-emp-write', 'EMPLOYEE_WRITE', 'Create and update employee records', 'EMPLOYEE');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-onb-manage', 'ONBOARDING_MANAGE', 'Initiate and execute onboarding checklists', 'ONBOARDING');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-onb-approve', 'ONBOARDING_APPROVE', 'Approve candidate onboarding completion', 'ONBOARDING');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-pay-manage', 'PAYROLL_MANAGE', 'Configure salary structures and run payroll calculations', 'PAYROLL');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-pay-approve', 'PAYROLL_APPROVE', 'Approve processed payroll runs', 'PAYROLL');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-ast-manage', 'ASSET_MANAGE', 'Register, allocate, return, and maintain IT assets', 'ASSETS');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-app-act', 'APPROVAL_ACT', 'Act on pending governance approval requests', 'APPROVALS');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-rep-view', 'REPORT_VIEW', 'Access operational reports and exports', 'REPORTS');
INSERT INTO permissions (id, code, description, module) VALUES ('perm-aud-view', 'AUDIT_VIEW', 'Inspect immutable audit logs and login history', 'AUDIT');

INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-user-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-emp-read');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-emp-write');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-onb-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-onb-approve');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-pay-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-pay-approve');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-ast-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-app-act');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-rep-view');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-super-admin', 'perm-aud-view');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-admin', 'perm-emp-read');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-admin', 'perm-emp-write');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-admin', 'perm-onb-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-admin', 'perm-onb-approve');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-admin', 'perm-app-act');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-admin', 'perm-rep-view');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-mgr', 'perm-emp-read');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-mgr', 'perm-onb-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-mgr', 'perm-onb-approve');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-mgr', 'perm-app-act');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-hr-mgr', 'perm-rep-view');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-admin', 'perm-emp-read');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-admin', 'perm-pay-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-admin', 'perm-pay-approve');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-admin', 'perm-app-act');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-admin', 'perm-rep-view');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-mgr', 'perm-emp-read');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-mgr', 'perm-pay-approve');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-mgr', 'perm-app-act');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-fin-mgr', 'perm-rep-view');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-it-admin', 'perm-emp-read');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-it-admin', 'perm-onb-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-it-admin', 'perm-ast-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-it-admin', 'perm-app-act');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-it-admin', 'perm-rep-view');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-it-supp', 'perm-onb-manage');
INSERT INTO role_permissions (role_id, permission_id) VALUES ('role-it-supp', 'perm-ast-manage');

INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-exec', 'EXEC', 'Executive Management', 'Corporate strategy and enterprise leadership', 'Arun Kumar');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-eng', 'ENG', 'Engineering', 'Platform engineering, architecture, and QA', 'Rahul Sharma');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-prod', 'PROD', 'Product', 'Product strategy and UX design', 'Sneha Kulkarni');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-hr', 'HR', 'Human Resources', 'People operations, talent acquisition, and compliance', 'Priya Patel');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-fin', 'FIN', 'Finance', 'Payroll operations, FP&A, and statutory reporting', 'Amit Verma');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-it', 'IT', 'IT & Infrastructure', 'Enterprise IT assets, cloud security, and workplace support', 'Ananya Iyer');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-ops', 'OPS', 'Operations', 'Facilities, vendor management, and business operations', 'Neha Gupta');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-sales', 'SALES', 'Sales', 'Enterprise revenue, account management, and partnerships', 'Arun Kumar');
INSERT INTO departments (id, code, name, description, head_name) VALUES ('dept-mkt', 'MKT', 'Marketing', 'Brand, product marketing, and growth operations', 'Sneha Kulkarni');

INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-vp-hcm', 'VP-HCM', 'VP of Human Capital', 'dept-exec', 9);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-prin-arch', 'PRIN-ARCH', 'Principal Architect', 'dept-eng', 8);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-sr-swe', 'SR-SWE', 'Senior Software Engineer', 'dept-eng', 6);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-fs-swe', 'FS-SWE', 'Full Stack Engineer', 'dept-eng', 4);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-lead-pm', 'LEAD-PM', 'Lead Product Manager', 'dept-prod', 7);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-head-hr', 'HEAD-HR', 'Head of People Operations', 'dept-hr', 8);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-cfo', 'CFC', 'Chief Financial Controller', 'dept-fin', 8);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-it-lead', 'IT-LEAD', 'Principal IT Infrastructure Lead', 'dept-it', 7);
INSERT INTO designations (id, code, title, department_id, level_rank) VALUES ('desig-ops-lead', 'OPS-LEAD', 'Operations Lead', 'dept-ops', 6);

INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-laptop', 'LAPTOP', 'Laptop', 'Corporate portable workstations (MacBook Pro, ThinkPad)');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-desktop', 'DESKTOP', 'Desktop', 'High-performance fixed engineering workstations');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-monitor', 'MONITOR', 'Monitor', 'External 4K / ultrawide office monitors');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-keyboard', 'KEYBOARD', 'Keyboard', 'Mechanical and ergonomic keyboards');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-mouse', 'MOUSE', 'Mouse', 'Wireless precision mice and trackpads');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-mobile', 'MOBILE_PHONE', 'Mobile phone', 'Corporate iOS and Android test/work devices');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-headset', 'HEADSET', 'Headset', 'Noise-cancelling enterprise communication headsets');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-idcard', 'ID_CARD', 'ID card', 'RFID smart building access badges');
INSERT INTO asset_categories (id, code, name, description) VALUES ('cat-other', 'OTHER', 'Other equipment', 'Docks, licenses, security keys, and accessories');

INSERT INTO onboarding_templates (id, name, department_id, active) VALUES ('tpl-default', 'Standard Enterprise Onboarding Checklist (10-Step)', NULL, 1);

INSERT INTO salary_structures (id, code, name, description, department_id, basic_percent, hra_percent, allowance_percent, pf_percent, professional_tax, default_tds_percent, active) VALUES ('ss-exec', 'EXEC-BAND', 'Executive & Principal Band', 'Principal, VP, and Controller compensation benchmark', NULL, 50.00, 25.00, 25.00, 12.00, 200.00, 15.00, 1);
INSERT INTO salary_structures (id, code, name, description, department_id, basic_percent, hra_percent, allowance_percent, pf_percent, professional_tax, default_tds_percent, active) VALUES ('ss-eng', 'ENG-BAND', 'Engineering & Product Band', 'Software Engineering and Product compensation structure', 'dept-eng', 50.00, 25.00, 25.00, 12.00, 200.00, 10.00, 1);
INSERT INTO salary_structures (id, code, name, description, department_id, basic_percent, hra_percent, allowance_percent, pf_percent, professional_tax, default_tds_percent, active) VALUES ('ss-ops', 'STD-BAND', 'Standard Corporate Band', 'HR, IT, Operations, and General Staff structure', NULL, 50.00, 25.00, 25.00, 12.00, 200.00, 8.00, 1);
