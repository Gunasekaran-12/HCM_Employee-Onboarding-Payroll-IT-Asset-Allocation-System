# Enterprise HCM Platform — User & Role Operations Guide

## 1. Demonstration Accounts (`dev` / `test` Profiles Only)
All seeded demo accounts use password `Password@123`:

| Role | Email | Primary Capabilities |
| :--- | :--- | :--- |
| `SUPER_ADMIN` | `superadmin@company.com` | User provisioning, role assignment, login audit history, full executive KPIs & all modules |
| `HR_ADMIN` | `hr.admin@company.com` | Employee directory CRUD, document upload/verification, onboarding pipeline & approval |
| `HR_MANAGER` | `hr.manager@company.com` | Employee management, onboarding task review & sign-off |
| `FINANCE_ADMIN` | `finance.admin@company.com` | Salary structures, employee salary configuration, payroll run execution & payslips |
| `FINANCE_MANAGER` | `finance.manager@company.com` | Payroll run verification, approval/rejection & financial reports |
| `IT_ADMIN` | `it.admin@company.com` | IT asset inventory, hardware allocations, returns, maintenance tracking & approvals |
| `IT_SUPPORT` | `it.support@company.com` | Register hardware, allocate/return assets, complete IT onboarding tasks |
| `EMPLOYEE` | `employee@company.com` | Personal dashboard, view/download own payslips, view allocated IT assets, update own profile |

## 2. Core Workflows
1. **Employee Onboarding -> Activation**: HR initiates candidate onboarding (`/onboarding`), departments check off assigned tasks across HR, IT, and Finance, and HR signs off (`/onboarding/{id}`) to convert the candidate into an active `Employee` record automatically.
2. **Compensation & Payroll Processing**: Finance configures individual salaries (`Configure Employee Salary`), initializes a monthly payroll run (`YYYY-MM`), triggers calculation (`Process`), approves the run (`Approve`), and generates immutable OpenPDF payslips downloadable per employee.
3. **IT Asset Custody Lifecycle**: IT Support registers hardware (`AVAILABLE`), allocates to active employees (`ALLOCATED`), records returns (`GOOD`/`DAMAGED`), logs maintenance tickets (`UNDER_MAINTENANCE`), and restores repaired equipment back to `AVAILABLE`.
4. **Access Governance & Password Security**: Super Admins provision users and review security login history (`/admin/users`); all users can change passwords and revoke all active sessions (`/settings`).
