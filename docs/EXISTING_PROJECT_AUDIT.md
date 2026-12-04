# Existing Project Audit — Oracle Enterprise HCM Transformation

**Audit Date**: 2026-12-04  
**Repository Root**: `d:\WEB PROJECTS\HCM`

## 1. Inspected Components & Environment Inventory
- **Backend (`backend/`)**: Spring Boot `3.4.3`, Java `21` LTS target (`JDK 23.0.1` active runtime), Maven `3.9.9`, `111` Java source classes across `15` packages (`auth`, `security`, `config`, `common`, `audit`, `department`, `employee`, `onboarding`, `payroll`, `assets`, `approvals`, `notifications`, `dashboard`, `reports`, `init`), `26` automated tests (`HcmContextAndFlywayTest`, `PayrollCalculatorServiceTest`, `JwtTokenProviderTest`, `AuthSecurityIntegrationTest`, `RbacAndIsolationIntegrationTest`, `DomainWorkflowsIntegrationTest`, `DevJwtInitializerTest`).
- **Frontend (`hcm-frontend/`)**: React `18.3.1`, TypeScript `5.6.x` (`strict`), Vite `6`, Tailwind CSS `3.4`, React Router `6`, Axios, TanStack Query `5`, React Hook Form + Zod, Recharts, Lucide React, `7` Vitest test files (`30` unit tests), `7` Playwright E2E browser specs.
- **Database & Migrations**: Flyway (`V1__init_schema.sql`, `V2__seed_reference_data.sql` for MySQL and Oracle) with `31` normalized tables (`ddl-auto: validate`). Local `MySQL80` service is running.
- **Oracle Environment Detected (`C:\Oracle\Middleware\Oracle_Home`)**:
  - **Installed**: Oracle Fusion Middleware / Forms Developer 12c (`frmbld.exe`, `frmcmp.exe`, `frmjdapi.jar`, `frmxmltools.jar`, `frmxml2f.bat`, `frmf2xml.bat`, `frmxmlv.bat`, `sqlplus.exe`, `webutil.olb`/`webutil.pll`, `rp2rro.pll`, bundled JDK).
  - **Missing Runtime Infrastructure**: No running Oracle Database instance (`OracleService*` = none, port `1521` closed, no `C:\app`/`C:\oraclexe`) and no configured WebLogic Forms Managed Server domain (`user_projects` = absent, ports `7001`/`9001` closed).

## 2. Feature Comparison Matrix

| Capability | Status | Findings & Gap Analysis |
| :--- | :--- | :--- |
| Authentication & JWT + HttpOnly Refresh Rotation | **Already Implemented** | In-memory access tokens, SHA-256 refresh family rotation & reuse revocation, 5-attempt lockout (`423`), rate limiting (`429`), `/logout-all`, password reset. |
| 8-Role RBAC & PII Masking | **Already Implemented** | 8 roles enforced via Spring Security & service checks; PAN/Aadhaar/Bank masking (`MaskingUtil`), cross-user isolation verified. |
| Employee Core CRUD, Documents, History | **Needs Improvement** | Core CRUD & verified document upload/download exist; missing formal **Department Transfers**, **Promotions**, and **Asset-Gated Exit Workflow**. |
| Onboarding Pipeline | **Already Implemented** | 10-step departmental checklist, progress tracking, duplicate-safe approval activating employee profile. Needs integration with Lifecycle Control Tower SLAs/dependencies. |
| Payroll Calculation & OpenPDF Payslips | **Already Implemented** | `BigDecimal` calculator, salary structures, salary history preservation, immutable runs, OpenPDF payslips. Missing **Payroll Intelligence Engine** (simulation, variance/unusual deduction alerts). |
| IT Asset Inventory & Concurrency Lock | **Already Implemented** | `@Version` + `PESSIMISTIC_WRITE` allocation lock, damaged returns, maintenance tickets. Missing **Depreciation**, **Warranty Alerts**, and **Exit Recovery Gates**. |
| Centralized Approvals & Basic Audit Log | **Partially Implemented** | Role-scoped approvals & `audit_logs` exist; missing **Correlation IDs**, **before/after field diffs**, **tamper-evident hash chain**, and dedicated **Compliance Evidence Center UI**. |
| Feature 1: Employee Lifecycle Control Tower | **Not Implemented** | Requires stage progression engine, task dependencies, overdue/SLA tracking, readiness score engine, and blocking-department dashboard. |
| Feature 2: Payroll Intelligence Engine | **Not Implemented** | Requires what-if payroll simulator, before/after comparison, explainable variance & deduction alerts. |
| Feature 3: Asset Lifecycle Intelligence | **Not Implemented** | Requires depreciation schedule, warranty expiry alerts, TCO/repair metrics, and mandatory exit clearance asset recovery. |
| Feature 4: Workforce Skills Intelligence | **Not Implemented** | Requires skills/certifications/projects repository, department skill matrix, and explainable skill-gap learning recommendations. |
| Feature 5: Compliance Evidence Center | **Partially Implemented** | Needs correlation ID filter, immutable SHA-256 log chaining, integrity verification endpoint, document access auditing, and UI console. |
| Event-Driven Transactional Outbox | **Not Implemented** | Current notifications are synchronous; needs `domain_events_outbox` table, idempotency keys, retry handling, failure tracking, and UI monitor. |
| Oracle PL/SQL Packages (10 Packages) | **Not Implemented** | Needs modular `oracle/database/packages/` (`PKG_HCM_*`) + PL/SQL triggers/indexes/tests; compilation requires live Oracle DB. |
| Native Oracle Forms 12c Modules (12 Modules) | **Requires Oracle Forms Runtime** | Oracle Forms 12c builder/compiler/XML2Forms exist locally (`C:\Oracle\Middleware\Oracle_Home`); `.fmb`/`.mmb`/`.olb` sources can be generated/validated locally via `frmxml2f.bat`, while `.fmx`/`.plx` runtime execution requires live Oracle DB + WebLogic Forms Services. |

