# Enterprise HCM Architecture — Oracle Forms, Spring Boot & React Integration

## 1. High-Level System Architecture

```mermaid
flowchart TB
    subgraph ClientTier ["Client Tier"]
        Browser["React 18 + TypeScript SPA<br/>(Port 3000 / Nginx 80)"]
        FormsClient["Oracle Forms 12c Java Client<br/>(Web Start / Browser Applet)"]
    end

    subgraph AppTier ["Application & Middleware Tier"]
        SpringBoot["Spring Boot 3.4 Modular Monolith<br/>(Java 21 LTS • Port 8080)<br/>Auth • Core HCM • 5 Intelligence Engines • Outbox"]
        FormsServlet["Oracle Fusion Middleware Forms Services<br/>(Forms Listener Servlet + Forms Runtime)"]
    end

    subgraph DataTier ["Database & PL/SQL Tier"]
        OracleDB["Oracle Database (prod / Forms Runtime)<br/>Flyway Schema (V1-V3) + 10 PKG_HCM_* PL/SQL Packages"]
        MySQLDB["MySQL 8.0 (dev Profile)<br/>Flyway Schema (V1-V3) + Archival Strategy"]
    end

    Browser -->|"HTTPS / REST + Bearer JWT + HttpOnly Cookie"| SpringBoot
    FormsClient -->|"HTTP/HTTPS Listener Servlet"| FormsServlet
    SpringBoot -->|"JPA / Hibernate (ddl-auto: validate) + HikariCP"| OracleDB
    SpringBoot -->|"JPA / Hibernate (dev Profile)"| MySQLDB
    FormsServlet -->|"SQL*Net / Native Record Locking & PL/SQL Calls"| OracleDB
```

## 2. Core Boundaries & Single Source of Truth
- **Authentication Boundary**:
  - **Web/SPA Tier**: Stateless 15-minute HMAC-SHA256 JWT access tokens in JS memory + `HttpOnly`, `SameSite=Lax` rotated refresh tokens in `refresh_tokens`.
  - **Oracle Forms 12c Tier**: Native Oracle Database session / Oracle Access Manager SSO boundary (`PKG_HCM_SECURITY`), keeping Forms Runtime record locks (`FOR UPDATE`) and session context explicit (JWT never masquerades as native Oracle Forms DB session auth).
- **Financial & Concurrency Integrity**:
  - Monetary calculations exclusively use `BigDecimal` (`RoundingMode.HALF_UP`, scale 2) in Java and `NUMBER(19,2)` in Oracle SQL/PL/SQL.
  - IT Asset allocations enforce pessimistic row locking (`SELECT ... FOR UPDATE`) plus `@Version` optimistic locking in Java and native Forms record locking in `.fmb` blocks.
  - Event-driven side effects persist atomically inside the same DB transaction via `domain_events_outbox` (`idempotency_key`, `status`, `retry_count`, `last_error`).

## 3. Entity Relationship Overview (Core + Intelligence Extensions)

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : grants
    DEPARTMENTS ||--o{ EMPLOYEES : contains
    EMPLOYEES ||--o{ EMPLOYEE_TRANSFERS : records
    EMPLOYEES ||--o{ EMPLOYEE_EXITS : initiates
    EMPLOYEE_EXITS ||--o{ ASSET_EXIT_RECOVERIES : blocks_until_cleared
    EMPLOYEES ||--o{ EMPLOYEE_SALARY_HISTORY : tracks
    PAYROLL_RUNS ||--o{ PAYSLIPS : generates
    PAYROLL_RUNS ||--o{ PAYROLL_VARIANCE_ALERTS : flags
    ASSETS ||--o{ ASSET_ALLOCATIONS : assigns
    ASSETS ||--o{ ASSET_MAINTENANCE : services
    ASSETS ||--o{ ASSET_DEPRECIATION_LEDGER : depreciates
    ONBOARDING_RECORDS ||--o{ ONBOARDING_TASKS : tracks
    ONBOARDING_TASKS ||--o{ LIFECYCLE_TASK_DEPENDENCIES : requires
    EMPLOYEES ||--o{ EMPLOYEE_SKILLS : holds
    EMPLOYEES ||--o{ EMPLOYEE_CERTIFICATIONS : earns
    AUDIT_LOGS }o--|| DOMAIN_EVENTS_OUTBOX : correlates
```

