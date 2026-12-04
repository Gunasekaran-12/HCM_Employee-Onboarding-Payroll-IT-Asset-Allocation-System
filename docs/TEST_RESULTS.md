# Enterprise HCM Platform — Test Execution Results

All reported test runs below were executed directly in this workspace after code changes. No tests were skipped or weakened.

## 1. Backend Test Suite (`mvn -f backend/pom.xml test`, `test` profile: H2 MySQL-mode + Flyway)

**Summary**: `24` tests run, `0` failures, `0` errors, `0` skipped (`BUILD SUCCESS`).

| Test Class | Scope | Tests | Result | Elapsed |
| :--- | :--- | :---: | :---: | :---: |
| `com.company.hcm.HcmContextAndFlywayTest` | Flyway `V1`/`V2` migration + Hibernate `ddl-auto: validate` + `DataInitializer` counts (8 roles, 8 users, 9 employees, 5 payroll runs) | 1 | Passed | 13.91 s |
| `com.company.hcm.payroll.PayrollCalculatorServiceTest` | `BigDecimal` `HALF_UP` scale-2 calculations, negative input guard, deductions > gross guard, salary history & structure calculations | 4 | Passed | 0.009 s |
| `com.company.hcm.security.JwtTokenProviderTest` | HS256 JWT generation, `uid`/`roles`/`iss`/`aud` claims validation, tampered/expired/wrong-issuer rejection, missing secret guard | 3 | Passed | 0.020 s |
| `com.company.hcm.security.AuthSecurityIntegrationTest` | Login + HttpOnly cookie + security headers, refresh rotation + family reuse revocation, `logout-all`, 5-attempt lockout (`423`), single-use password reset, unauthenticated `401`, `60 req/min` rate limit (`429`) | 7 | Passed | 6.363 s |
| `com.company.hcm.security.RbacAndIsolationIntegrationTest` | `EMPLOYEE` denied privileged endpoints (`403`), cross-user isolation (`403`), cross-module HR/IT/Finance approval isolation, `SUPER_ADMIN` user provisioning + `PUT` role updates + `405` method handling | 4 | Passed | 1.850 s |
| `com.company.hcm.workflows.DomainWorkflowsIntegrationTest` | Employee CRUD/conflict/status transitions/document upload-verify-download; Onboarding 10-step checklist + duplicate-safe approval; Payroll salary config/create/process/approve/immutability/OpenPDF `%PDF`; Asset register/allocate/conflict/return `DAMAGED`/maintenance completion; Approval decision + audit trail | 5 | Passed | 1.895 s |

## 2. Frontend Build, Lint & Unit Tests (`hcm-frontend/`)
Executed cleanly after all source edits:
- `npm run typecheck` (`tsc --noEmit`): **Passed** (0 errors)
- `npm run lint` (`eslint .`): **Passed** (0 errors, 0 warnings)
- `npm run build` (`tsc -b` + `vite build`): **Passed** (`7.23s`, output `dist/assets/index-BU4lqjRO.js`)
- `npm test` (`vitest run`): **7 test files passed (7), 30 tests passed (30)** in `2.86s`:
  - `src/test/ErrorHandler.test.ts` (6 tests)
  - `src/test/formatters.test.ts` (11 tests)
  - `src/test/AuthContext.test.tsx` (2 tests — in-memory access token storage, zero `localStorage` tokens, silent `/auth/refresh` mount restore, `logoutAll` cleanup)
  - `src/test/RoleGuard.test.tsx` (2 tests)
  - `src/test/DataTable.test.tsx` (4 tests)
  - `src/test/PayslipModal.test.tsx` (2 tests)
  - `src/test/LoginPage.test.tsx` (3 tests)

## 3. End-to-End Browser Tests (Playwright + Headless Google Chrome)
Executed against live Spring Boot (`test` profile on port `8080`) + Vite dev server (`port 3000`):
- **6 passed (`13.6s`)**:
  1. Unauthenticated route redirect to `/login` & HTTP `401` invalid credentials error banner
  2. `SUPER_ADMIN` login -> Executive Dashboard -> `/admin/users` user provisioning
  3. `HR_ADMIN` login -> RBAC sidebar checks -> Onboarding candidate initiation -> Executive approval -> `COMPLETED`
  4. `FINANCE_ADMIN` login -> Payroll draft cycle creation (`YYYY-MM`)
  5. `IT_ADMIN` login -> IT Asset registration in inventory table
  6. `EMPLOYEE` login -> RBAC route hiding & direct `/admin/users` navigation blocked via `/403`

*(Note: After Playwright passed, `vite.config.ts` was updated exclusively to scope `vitest` to `src/` so `npm test` does not attempt to execute Playwright `e2e/` files.)*

## 4. Environment & Unverified Targets
- **Oracle Database (`prod` profile / `oracle/V1__init_schema.sql`)**: Not executed at runtime because no Oracle Database instance (`sqlplus` / XE / 23ai / 26ai) is installed locally.
- **Docker Compose**: Compose & Dockerfiles were created cleanly, not executed because Docker daemon is not running in this environment.
- **Local MySQL 8.0 (`dev` profile)**: Service `MySQL80` is running locally, but `DB_PASSWORD` is not configured in environment variables here; therefore live `dev`-profile startup against MySQL 8.0 awaits operator credentials and cleanup of the pre-existing legacy `hcm_db` tables.
