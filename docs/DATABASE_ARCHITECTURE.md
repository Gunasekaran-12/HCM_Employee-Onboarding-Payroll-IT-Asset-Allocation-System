# Database Architecture (Oracle 23ai/26ai & MySQL 8 Dual-Target, 42 Normalized Tables)

## 1. Schema Evolution Overview
- **V1 (`V1__init_schema.sql`)**: 31 core RBAC, employee, department, designation, salary, payslip, asset, onboarding, approval, notification, and audit tables.
- **V2 (`V2__seed_data.sql`)**: Normalized departments, designations, RBAC permissions, salary structures, asset categories, and seed records.
- **V3 (`V3__enterprise_intelligence_and_events.sql`)**:
  - Extends `audit_logs` (`correlation_id`, `previous_value`, `new_value`, `reason`, `checksum_sha256`, `prev_checksum_sha256`) and `onboarding_tasks` (`sla_due_at`, `is_blocked`, `blocking_reason`).
  - Adds **11 enterprise tables** + `10` baseline `skills_catalog` entries (**42 total tables**).

## 2. Entity Relationship Diagram (Mermaid)
```mermaid
erDiagram
    EMPLOYEES ||--o{ EMPLOYEE_TRANSFERS : "mobility"
    EMPLOYEES ||--o{ EMPLOYEE_EXITS : "separations"
    EMPLOYEES ||--o{ ASSET_EXIT_RECOVERIES : "returns"
    ASSETS ||--|| ASSET_DEPRECIATION_LEDGER : "depreciates"
    ASSETS ||--o{ ASSET_EXIT_RECOVERIES : "recovered_in"
    EMPLOYEE_EXITS ||--o{ ASSET_EXIT_RECOVERIES : "gates"
    ONBOARDING_RECORDS ||--o{ ONBOARDING_TASKS : "contains"
    ONBOARDING_RECORDS ||--o{ LIFECYCLE_STAGES : "tracks"
    ONBOARDING_TASKS ||--o{ LIFECYCLE_TASK_DEPENDENCIES : "prereq"
    EMPLOYEES ||--o{ PAYROLL_VARIANCE_ALERTS : "monitored_for"
    EMPLOYEES ||--o{ PAYROLL_SIMULATIONS : "modeled_for"
    EMPLOYEES ||--o{ EMPLOYEE_SKILLS : "possesses"
    SKILLS_CATALOG ||--o{ EMPLOYEE_SKILLS : "defines"
    INTERNAL_OPPORTUNITIES ||--o{ OPPORTUNITY_REQUIRED_SKILLS : "requires"
    AUDIT_LOGS {
        varchar id PK
        varchar correlation_id
        varchar prev_checksum_sha256
        varchar checksum_sha256
    }
    DOMAIN_EVENTS_OUTBOX {
        varchar id PK
        varchar idempotency_key UK
        varchar status
        int retry_count
    }
```

## 3. Oracle DDL, Triggers, & Indexes (`oracle/database/`)
- **Immutability Triggers** (`triggers/hcm_integrity_triggers.sql`): Blocks destructive `UPDATE`/`DELETE` mutations on `audit_logs`, approved/paid `payroll_runs`, and finalized `payslips`.
- **Performance Indexes** (`indexes/hcm_performance_indexes.sql`): Targeted B-tree composite indexes across `employees`, `payslips`, `assets`, `onboarding_tasks`, `payroll_variance_alerts`, and `domain_events_outbox`.
- **Reconciliation** (`migrations/reconcile_oracle_migration.sql`): Validates object count (42 tables, 10 packages, triggers) and Flyway history consistency.
