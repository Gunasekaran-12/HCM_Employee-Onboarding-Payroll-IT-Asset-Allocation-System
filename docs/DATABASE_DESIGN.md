# Enterprise HCM Platform — Normalized Database Architecture

## 1. Dual-Engine Flyway Strategy
Schema management uses **Flyway** (`spring.jpa.hibernate.ddl-auto=validate`) across 31 normalized relational tables:
- **Production Profile (`prod`) — Oracle Database 23ai / 26ai Free**:
  - Migrations: `backend/src/main/resources/db/migration/oracle/V1__init_schema.sql` & `V2__seed_reference_data.sql`
  - Driver: `oracle.jdbc.OracleDriver` (`ojdbc11`), `org.hibernate.dialect.OracleDialect`, `flyway-database-oracle`
  - Oracle types: `VARCHAR2`, `NUMBER(1,0)` booleans, `NUMBER(19,2)` currency precision, `CLOB` payloads.
  - Note: Runtime Oracle verification requires an active Oracle 23ai/26ai instance (`ORACLE_DB_URL`), which is external to local offline development.
- **Development Profile (`dev`) & Test Profile (`test`) — MySQL 8.0 / H2 MySQL Mode**:
  - Migrations: `backend/src/main/resources/db/migration/mysql/V1__init_schema.sql` & `V2__seed_reference_data.sql`
  - Validated cleanly at startup via Flyway `DbMigrate` + Hibernate `validate`.

## 2. Schema Inventory (31 Tables)

| Domain | Tables |
| :--- | :--- |
| **Identity & RBAC (5)** | `roles`, `permissions`, `role_permissions`, `users`, `user_roles` |
| **Token & Auth Audit (3)** | `refresh_tokens`, `password_reset_tokens`, `login_history` |
| **Organization (2)** | `departments`, `designations` |
| **Employees & Docs (3)** | `employees`, `employee_documents`, `employee_history` |
| **Onboarding (3)** | `onboarding_templates`, `onboarding_records`, `onboarding_tasks` |
| **Payroll & Compensation (7)** | `salary_structures`, `salary_components`, `employee_salary_history`, `payroll_runs`, `payslips`, `payroll_earnings`, `payroll_deductions` |
| **IT Assets (4)** | `asset_categories`, `assets`, `asset_allocations`, `asset_maintenance` |
| **Governance & Alerts (4)** | `approval_requests`, `approval_history`, `notifications`, `audit_logs` |

## 3. Core Integrity & Financial Design Controls
- **No Unstructured Blob Tables**: All salary components, earnings, deductions, employee history, asset custody transfers, and approval decisions are decomposed into child tables with foreign keys.
- **Historical Salary Preservation**: `employee_salary_history` uses `effective_from` and `effective_to` dates; salary modifications close the active row instead of mutating past payroll references.
- **Concurrency Safety**: `assets` includes a Hibernate optimistic `@Version` column alongside repository `PESSIMISTIC_WRITE` row locking (`SELECT ... FOR UPDATE`) to prevent double allocation.
- **Exact Monetary Precision**: Monetary columns use `DECIMAL(19,2)` (MySQL) / `NUMBER(19,2)` (Oracle) mapped strictly to Java `BigDecimal` with `RoundingMode.HALF_UP`.
- **Immutable Audit Trail**: `audit_logs` and `login_history` record actor ID, email, role, entity type, entity ID, action, details, IP address, and timestamp.
