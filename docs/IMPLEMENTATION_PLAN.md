# HCM Platform — Modernization Implementation Plan (Phase 1)

## Phased Execution Roadmap

### Phase 1: Project Audit & Baseline Documentation (Completed)
- Inspect `backend/`, `hcm-frontend/`, MySQL `hcm_db`, and system toolchains.
- Produce `PROJECT_AUDIT.md`, `ARCHITECTURE.md`, `SECURITY_AUDIT.md`, `IMPLEMENTATION_PLAN.md`, and `TESTING_STRATEGY.md`.

### Phase 2: Backend Stack Upgrade & Database Migration Layer
- Upgrade `backend/pom.xml` to **Java 21 LTS**, **Spring Boot 3.4.3** (stable), adding:
  - `spring-boot-starter-validation`
  - `spring-boot-starter-actuator` + `micrometer-core`
  - `springdoc-openapi-starter-webmvc-ui`
  - `flyway-core`, `flyway-mysql`, `flyway-database-oracle`
  - `com.oracle.database.jdbc:ojdbc11`
  - `io.jsonwebtoken:jjwt-api`, `jjwt-impl`, `jjwt-jackson`
  - `com.github.librepdf:openpdf`
- Refactor package structure from `com.guna.backend` to modular `com.company.hcm.*`.
- Create `application.yml`, `application-dev.yml` (MySQL 8), `application-test.yml` (isolated test DB), `application-prod.yml` (Oracle 26ai / OCI).
- Write Flyway `V1__init_schema.sql` and `V2__seed_data.sql` for MySQL (`db/migration/mysql`) and Oracle (`db/migration/oracle`).

### Phase 3: Enterprise Authentication & Granular RBAC
- Implement 8 roles (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`, `FINANCE_ADMIN`, `FINANCE_MANAGER`, `IT_ADMIN`, `IT_SUPPORT`, `EMPLOYEE`) + permissions tables.
- Implement JJWT access tokens (15m), DB-hashed refresh tokens with rotation & reuse detection (`HttpOnly` cookie + JSON support), `/logout`, `/logout-all`, `/forgot-password`, `/reset-password`, `/change-password`, account lockout, login history, rate limiter, and Admin User CRUD.

### Phase 4: Domain Modules & `/api/v1` REST APIs
- **Department & Designation**: Normalized tables + `/api/v1/departments`.
- **Employee & Documents**: Full lifecycle states, masked sensitive DTOs, secure multipart document upload/download (`/api/v1/employees/**`).
- **Onboarding**: Configurable onboarding templates/tasks, departmental sign-offs, duplicate-safe employee conversion (`/api/v1/onboarding/**`).
- **Payroll**: Salary structures, salary components, salary history, `BigDecimal` calculator, duplicate prevention, locked approved runs, real OpenPDF payslips (`/api/v1/payroll/**`).
- **IT Assets**: Categories, `PESSIMISTIC_WRITE` + `@Version` race-safe allocation, return condition & damaged workflow, asset maintenance records (`/api/v1/assets/**`).
- **Approvals, Notifications, Audit, Reports, Role Dashboards**: `/api/v1/approvals/**`, `/api/v1/notifications/**`, `/api/v1/reports/**`, `/api/v1/dashboard/{role}`.
- Maintain `/api/v1` canonical routes cleanly across backend and frontend.

### Phase 5: Enterprise Frontend Modernization (`hcm-frontend/`)
- Migrate Axios client to `/api/v1` with `withCredentials: true`, in-memory access token, and silent `/auth/refresh` interceptor queue.
- Update RBAC guards & Sidebar for the 8 enterprise roles.
- Add Password Reset / Forgot Password / Change Password views, Admin User & Role Management page, Salary Structure & Configuration UI, Employee Document management, Asset Maintenance tab/modal, Role-specific Dashboard metrics, Settings page, and eliminate all ESLint warnings.

### Phase 6: Comprehensive Automated Testing & QA
- Backend JUnit 5 + Mockito + MockMvc + Integration tests (Auth, RBAC negative tests, Employee, Onboarding, Payroll calculations & concurrency, Asset double-allocation race safety, Approvals).
- Frontend Vitest + React Testing Library tests + Playwright E2E suite covering the 15 end-to-end enterprise workflows.

### Phase 7: Production Infrastructure, CI/CD & Documentation
- Dockerfiles (`docker/backend.Dockerfile`, `docker/frontend.Dockerfile`), `docker-compose.yml`, `.dockerignore`, `.env.example`.
- GitHub Actions workflow (`.github/workflows/ci.yml`).
- Full documentation suite (`README.md`, `API_DOCUMENTATION.md`, `DATABASE_DESIGN.md`, `SECURITY_ARCHITECTURE.md`, `DEPLOYMENT_GUIDE.md`, `USER_GUIDE.md`, `BUG_FIX_REPORT.md`, `TEST_RESULTS.md`, `SECURITY_TEST_RESULTS.md`).
