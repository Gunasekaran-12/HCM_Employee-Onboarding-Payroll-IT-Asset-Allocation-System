-- ============================================================================
-- Enterprise HCM Platform - Reference Data Seed (MySQL 8.0 / Test H2)
-- Version: V2
-- ============================================================================

INSERT INTO roles (id, name, description) VALUES
('role-super-admin', 'SUPER_ADMIN', 'Full enterprise administration, user/role management, system governance'),
('role-hr-admin', 'HR_ADMIN', 'Full employee lifecycle, onboarding administration, document verification'),
('role-hr-mgr', 'HR_MANAGER', 'Approve onboarding and workforce lifecycle actions'),
('role-fin-admin', 'FINANCE_ADMIN', 'Configure salary structures, process and manage payroll'),
('role-fin-mgr', 'FINANCE_MANAGER', 'Review and approve payroll disbursements'),
('role-it-admin', 'IT_ADMIN', 'Full IT hardware/software inventory and maintenance governance'),
('role-it-supp', 'IT_SUPPORT', 'Allocate, return, and service company IT assets'),
('role-emp', 'EMPLOYEE', 'Self-service profile, payslips, documents, and assigned assets');

INSERT INTO permissions (id, code, description, module) VALUES
('perm-user-manage', 'USER_MANAGE', 'Create, lock, unlock, and assign roles to users', 'AUTH'),
('perm-emp-read', 'EMPLOYEE_READ', 'View employee directory and profiles', 'EMPLOYEE'),
('perm-emp-write', 'EMPLOYEE_WRITE', 'Create and update employee records', 'EMPLOYEE'),
('perm-onb-manage', 'ONBOARDING_MANAGE', 'Initiate and execute onboarding checklists', 'ONBOARDING'),
('perm-onb-approve', 'ONBOARDING_APPROVE', 'Approve candidate onboarding completion', 'ONBOARDING'),
('perm-pay-manage', 'PAYROLL_MANAGE', 'Configure salary structures and run payroll calculations', 'PAYROLL'),
('perm-pay-approve', 'PAYROLL_APPROVE', 'Approve processed payroll runs', 'PAYROLL'),
('perm-ast-manage', 'ASSET_MANAGE', 'Register, allocate, return, and maintain IT assets', 'ASSETS'),
('perm-app-act', 'APPROVAL_ACT', 'Act on pending governance approval requests', 'APPROVALS'),
('perm-rep-view', 'REPORT_VIEW', 'Access operational reports and exports', 'REPORTS'),
('perm-aud-view', 'AUDIT_VIEW', 'Inspect immutable audit logs and login history', 'AUDIT');

INSERT INTO role_permissions (role_id, permission_id) VALUES
('role-super-admin', 'perm-user-manage'),
('role-super-admin', 'perm-emp-read'),
('role-super-admin', 'perm-emp-write'),
('role-super-admin', 'perm-onb-manage'),
('role-super-admin', 'perm-onb-approve'),
('role-super-admin', 'perm-pay-manage'),
('role-super-admin', 'perm-pay-approve'),
('role-super-admin', 'perm-ast-manage'),
('role-super-admin', 'perm-app-act'),
('role-super-admin', 'perm-rep-view'),
('role-super-admin', 'perm-aud-view'),
('role-hr-admin', 'perm-emp-read'),
('role-hr-admin', 'perm-emp-write'),
('role-hr-admin', 'perm-onb-manage'),
('role-hr-admin', 'perm-onb-approve'),
('role-hr-admin', 'perm-app-act'),
('role-hr-admin', 'perm-rep-view'),
('role-hr-mgr', 'perm-emp-read'),
('role-hr-mgr', 'perm-onb-manage'),
('role-hr-mgr', 'perm-onb-approve'),
('role-hr-mgr', 'perm-app-act'),
('role-hr-mgr', 'perm-rep-view'),
('role-fin-admin', 'perm-emp-read'),
('role-fin-admin', 'perm-pay-manage'),
('role-fin-admin', 'perm-pay-approve'),
('role-fin-admin', 'perm-app-act'),
('role-fin-admin', 'perm-rep-view'),
('role-fin-mgr', 'perm-emp-read'),
('role-fin-mgr', 'perm-pay-approve'),
('role-fin-mgr', 'perm-app-act'),
('role-fin-mgr', 'perm-rep-view'),
('role-it-admin', 'perm-emp-read'),
('role-it-admin', 'perm-onb-manage'),
('role-it-admin', 'perm-ast-manage'),
('role-it-admin', 'perm-app-act'),
('role-it-admin', 'perm-rep-view'),
('role-it-supp', 'perm-onb-manage'),
('role-it-supp', 'perm-ast-manage');

INSERT INTO departments (id, code, name, description, head_name) VALUES
('dept-exec', 'EXEC', 'Executive Management', 'Corporate strategy and enterprise leadership', 'Arun Kumar'),
('dept-eng', 'ENG', 'Engineering', 'Platform engineering, architecture, and QA', 'Rahul Sharma'),
('dept-prod', 'PROD', 'Product', 'Product strategy and UX design', 'Sneha Kulkarni'),
('dept-hr', 'HR', 'Human Resources', 'People operations, talent acquisition, and compliance', 'Priya Patel'),
('dept-fin', 'FIN', 'Finance', 'Payroll operations, FP&A, and statutory reporting', 'Amit Verma'),
('dept-it', 'IT', 'IT & Infrastructure', 'Enterprise IT assets, cloud security, and workplace support', 'Ananya Iyer'),
('dept-ops', 'OPS', 'Operations', 'Facilities, vendor management, and business operations', 'Neha Gupta'),
('dept-sales', 'SALES', 'Sales', 'Enterprise revenue, account management, and partnerships', 'Arun Kumar'),
('dept-mkt', 'MKT', 'Marketing', 'Brand, product marketing, and growth operations', 'Sneha Kulkarni');

INSERT INTO designations (id, code, title, department_id, level_rank) VALUES
('desig-vp-hcm', 'VP-HCM', 'VP of Human Capital', 'dept-exec', 9),
('desig-prin-arch', 'PRIN-ARCH', 'Principal Architect', 'dept-eng', 8),
('desig-sr-swe', 'SR-SWE', 'Senior Software Engineer', 'dept-eng', 6),
('desig-fs-swe', 'FS-SWE', 'Full Stack Engineer', 'dept-eng', 4),
('desig-lead-pm', 'LEAD-PM', 'Lead Product Manager', 'dept-prod', 7),
('desig-head-hr', 'HEAD-HR', 'Head of People Operations', 'dept-hr', 8),
('desig-cfo', 'CFC', 'Chief Financial Controller', 'dept-fin', 8),
('desig-it-lead', 'IT-LEAD', 'Principal IT Infrastructure Lead', 'dept-it', 7),
('desig-ops-lead', 'OPS-LEAD', 'Operations Lead', 'dept-ops', 6);

INSERT INTO asset_categories (id, code, name, description) VALUES
('cat-laptop', 'LAPTOP', 'Laptop', 'Corporate portable workstations (MacBook Pro, ThinkPad)'),
('cat-desktop', 'DESKTOP', 'Desktop', 'High-performance fixed engineering workstations'),
('cat-monitor', 'MONITOR', 'Monitor', 'External 4K / ultrawide office monitors'),
('cat-keyboard', 'KEYBOARD', 'Keyboard', 'Mechanical and ergonomic keyboards'),
('cat-mouse', 'MOUSE', 'Mouse', 'Wireless precision mice and trackpads'),
('cat-mobile', 'MOBILE_PHONE', 'Mobile phone', 'Corporate iOS and Android test/work devices'),
('cat-headset', 'HEADSET', 'Headset', 'Noise-cancelling enterprise communication headsets'),
('cat-idcard', 'ID_CARD', 'ID card', 'RFID smart building access badges'),
('cat-other', 'OTHER', 'Other equipment', 'Docks, licenses, security keys, and accessories');

INSERT INTO onboarding_templates (id, name, department_id, active) VALUES
('tpl-default', 'Standard Enterprise Onboarding Checklist (10-Step)', NULL, TRUE);

INSERT INTO salary_structures (id, code, name, description, department_id, basic_percent, hra_percent, allowance_percent, pf_percent, professional_tax, default_tds_percent, active) VALUES
('ss-exec', 'EXEC-BAND', 'Executive & Principal Band', 'Principal, VP, and Controller compensation benchmark', NULL, 50.00, 25.00, 25.00, 12.00, 200.00, 15.00, TRUE),
('ss-eng', 'ENG-BAND', 'Engineering & Product Band', 'Software Engineering and Product compensation structure', 'dept-eng', 50.00, 25.00, 25.00, 12.00, 200.00, 10.00, TRUE),
('ss-ops', 'STD-BAND', 'Standard Corporate Band', 'HR, IT, Operations, and General Staff structure', NULL, 50.00, 25.00, 25.00, 12.00, 200.00, 8.00, TRUE);
