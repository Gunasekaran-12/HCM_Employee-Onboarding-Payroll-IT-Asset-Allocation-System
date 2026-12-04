# HCM Platform — Existing Project Audit (Phase 1)

**Audit Date:** December 3, 2026  
**Scope:** Full-stack inspection of `backend/`, `hcm-frontend/`, `frontend/`, database schema (`hcm_db` on MySQL 8.0.40), build configurations, security posture, and test coverage.

---

## 1. Executive Summary

The existing HCM application is a functional MVP consisting of a React 18 + TypeScript + Vite frontend (`hcm-frontend/`) and a Spring Boot `4.1.0-M4` backend (`backend/`) connected to MySQL 8.0 (`hcm_db`). While core CRUD paths and seeded datasets operate end-to-end, the codebase exhibits **critical security gaps, flat monolithic layering, unversioned DDL auto-update persistence, hardcoded secrets, N+1 query patterns, incomplete domain normalization, and minimal backend test assertions**.

---

## 2. Inventory of Existing Codebase

| Area | Current State | Location |
|---|---|---|
| **Backend Framework** | Spring Boot `4.1.0-M4` (milestone release), Java 17 target on JDK 23 | `backend/pom.xml` |
| **Backend Packages** | Flat `com.guna.backend.{config,controller,dto,entity,init,repository,security}` (no service layer) | `backend/src/main/java/com/guna/backend/` |
| **Frontend App** | React 18.3.1, TypeScript ~5.6.3, Vite 6.0.3, Tailwind 3.4.16, TanStack Query 5, Zod, Recharts | `hcm-frontend/` |
| **Unused Directory** | Empty `frontend/` folder at project root | `frontend/` |
| **Database** | MySQL 8.0.40 (`hcm_db` with 11 auto-generated tables); no Flyway/Liquibase migrations | `backend/src/main/resources/application.properties` |
| **Infrastructure** | No Dockerfiles, no `docker-compose.yml`, no `.github/workflows/`, no `.env.example` at root | Root workspace |
| **Baseline Tests** | Frontend: 6 Vitest files (28 tests passing, 81 ESLint warnings). Backend: 2 JUnit files (10 tests passing via direct controller calls, no MockMvc HTTP security tests) | `hcm-frontend/src/test/`, `backend/src/test/` |

---

## 3. Detailed Findings by Category

### 3.1 What Currently Works
- End-to-end connectivity between `hcm-frontend/` (`localhost:3000` with Vite `/api` proxy) and `backend/` (`localhost:8080`).
- Database seeding (`DataInitializer`) populates 5 users, 8 employees, 8 IT assets, 8 onboarding workflows, 6 payroll cycles, 48 payslip records, 10 approval items, 9 notifications, and 9 audit log entries.
- Frontend design system, responsive layout, Indian Rupee (`₹`) formatting, CSV exports, and TanStack Query hooks.

### 3.2 Broken / Partially Implemented Features
1. **Payslip PDF Download**: `PayrollController.downloadPayslip` returns plain text (`MediaType.TEXT_PLAIN`, `.txt`) rather than an actual PDF document.
2. **Duplicate Asset Allocation Race Condition**: `AssetController.allocate` checks `"AVAILABLE".equals(asset.getStatus())` without `@Transactional`, `@Version` optimistic locking, or pessimistic locking, allowing concurrent allocation races.
3. **Onboarding Approval Employee Duplicate Risk**: `OnboardingController.approveOnboarding` creates an `Employee` without verifying whether `email` already exists in `employees` (which can throw an unhandled SQL unique constraint exception).
4. **Forgot Password / Reset Password / Change Password / Admin User Management**: Missing completely from backend and frontend.
5. **Salary Structure & Component Configuration**: `PayrollController.determineGrossSalary` hardcodes 3 tiers (`140000`, `110000`, `85000`) in Java code rather than reading configurable database salary structures and components.
6. **Document Verification & Management**: No `employee_documents` entity or file upload/download endpoints.
7. **Asset Maintenance Log**: No `asset_maintenance` history entity or workflow endpoint.

### 3.3 Security Vulnerabilities (Summary — see `SECURITY_AUDIT.md`)
- **Missing Backend RBAC Enforcement**: `SecurityConfig` only enforces `.anyRequest().authenticated()`; `EMPLOYEE` users can invoke administrative endpoints (`/api/employees`, `/api/payroll/runs`, `/api/approvals/{id}/action`).
- **Custom Non-Standard JWT & Hardcoded Secret**: `JwtTokenProvider` hardcodes `SECRET` in source code and emits a 2-part custom base64 payload instead of RFC 7519 JWT with `iss`, `aud`, `jti`, and short TTL.
- **No Refresh Token / Session Revocation**: Tokens live 24 hours; logout does not invalidate tokens; tokens are stored in browser `localStorage`.
- **No Account Lockout, Rate Limiting, or Login History**: Vulnerable to brute-force credential stuffing.
- **Hardcoded Fallback DB Password**: `application.properties` contains `${DB_PASSWORD:Guna@123}`.
- **Unmasked Sensitive Data**: `Employee` entities containing raw PAN, Aadhaar, and bank account numbers are serialized directly from controllers without DTO projection/masking.

### 3.4 Database Design & Performance Problems
- **No Schema Versioning**: Relies on `spring.jpa.hibernate.ddl-auto=update`, unsafe for production or Oracle migrations.
- **Entity Exposure & Missing Normalization**:
  - `departments` and `designations` are plain strings on `Employee` instead of normalized tables.
  - `payroll_records` has no FK constraint to `payroll_runs` or `employees`, nor a unique constraint `(payroll_run_id, employee_id)` or `(employee_id, period)`.
  - `users` stores a single `role` string instead of normalized `roles`, `permissions`, `user_roles`, `role_permissions`.
- **N+1 Query Bottlenecks**:
  - `Asset.history` and `OnboardingRecord.tasks` use `FetchType.EAGER`, generating repeated `SELECT` queries per row during paginated list requests (confirmed in Hibernate logs).
  - `PayrollController.processRun` and `DashboardController.getStats` call `employeeRepository.findAll()` in memory instead of filtered/aggregate queries.

### 3.5 Code Structure, Naming & Quality Issues
- Controllers directly inject repositories and contain business logic, audit logging boilerplate (`recordAudit` duplicated across controllers), and `ResponseEntity<?>` untyped returns.
- No centralized `@RestControllerAdvice` global exception handler or Bean Validation (`@Valid`) annotations on DTOs.
- API paths use `/api/...` without `/api/v1/...` versioning; no OpenAPI/Swagger documentation.
- Frontend ESLint emits 81 `no-explicit-any` warnings across API services and modals.
- `backend/pom.xml` uses unstable milestone `4.1.0-M4` instead of stable Spring Boot `3.4.x` LTS-aligned release and targets Java 17 instead of Java 21 LTS.

---

## 4. Environment Constraints Discovered
- **Available Locally**: JDK 23.0.1, Apache Maven 3.9.9, Node.js v20.19.4, MySQL Server 8.0.40 (`localhost:3306`).
- **Unavailable Locally**: Oracle Database (`sqlplus` / Oracle XE / 26ai) and Docker Engine are not installed in this Windows environment.
- **Mitigation Strategy**: Upgrade the project with production-ready Oracle JDBC (`ojdbc11`), Oracle Flyway migrations (`db/migration/oracle`), and `application-prod.yml` for Oracle AI Database 26ai / OCI Autonomous Database, while keeping `application-dev.yml` verified live against MySQL 8.0 and documenting exact Oracle verification steps transparently.
