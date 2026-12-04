# Enterprise HCM Platform — Bug Fix & Hardening Report

This report documents every functional, security, schema, and frontend integration defect identified and fixed during modernization.

## 1. Security & Authentication Fixes
1. **Access Token Exposure in `localStorage` (`hcm-frontend/src/utils/storage.ts`, `AuthContext.tsx`, `client.ts`)**:
   - *Issue*: Previous implementation persisted JWTs in `localStorage` (`hcm_access_token`), exposing credentials to XSS scripts.
   - *Fix*: Moved access tokens strictly to in-memory JS module state and implemented `withCredentials: true` silent session restoration via `POST /api/v1/auth/refresh` backed by `HttpOnly`, `SameSite=Lax` rotated cookies and SHA-256 refresh token family reuse revocation.
2. **Legacy `/api` Base URL Mismatch (`hcm-frontend/.env`, `.env.example`)**:
   - *Issue*: Discovered during live Playwright browser E2E testing — `.env` still pointed to `http://localhost:8080/api`, causing login POSTs to miss `/api/v1/auth/login` and return `HTTP 401` across all sign-ins.
   - *Fix*: Updated `.env` and `.env.example` to `VITE_API_BASE_URL=/api/v1` so requests route through same-origin Vite proxy cleanly (`HttpOnly` cookie compatibility + `/api/v1` versioning).
3. **Method-Level Error Leakage (`GlobalExceptionHandler.java`)**:
   - *Issue*: Unsupported HTTP methods (`HttpRequestMethodNotSupportedException`) fell into generic `Exception` handling and returned HTTP `500` instead of `405 Method Not Allowed`.
   - *Fix*: Added dedicated `@ExceptionHandler(HttpRequestMethodNotSupportedException.class)` returning clean `405` `ApiResponse`.
4. **Account Lockout & Rate Limiting**:
   - *Fix*: Enforced `5` failed login lockout (`423 Locked`, `15m` TTL) + `AuthRateLimitFilter` (`60 req/min` per IP returning `429 Too Many Requests`).

## 2. Backend Domain & Data Integrity Fixes
5. **Employment Status Validation Gap (`EmployeeService.java`)**:
   - *Issue*: Detected by `DomainWorkflowsIntegrationTest` — frontend forms submit `PROBATION` / `NOTICE_PERIOD`, whereas `EmployeeService.VALID_STATUSES` omitted `PROBATION` and `NOTICE_PERIOD`, rejecting valid creates/updates with HTTP `400`.
   - *Fix*: Added `PROBATION` and `NOTICE_PERIOD` to `VALID_STATUSES` consistently with schema definitions and UI schemas.
6. **Concurrent Double Allocation Prevention (`AssetRepository`, `AssetService`)**:
   - *Issue*: Unsynchronized read-check-save on asset allocation risked allocating one device to two employees concurrently.
   - *Fix*: Added optimistic locking (`@Version`) plus `PESSIMISTIC_WRITE` (`findByIdForUpdate`) and explicit `409 Conflict` handling.
7. **Normalized Reference Lookup & Duplicate Onboarding Protection**:
   - *Fix*: Replaced hardcoded schema assumptions with 31-table Flyway migrations (`V1`/`V2`), idempotent onboarding approval checks (`409` on repeat sign-off), and salary history preservation (`effective_to` closure).

## 3. Frontend Integration, Typing & Accessibility Fixes
8. **Normalized Error Fallback Bug (`hcm-frontend/src/services/api/error-handler.ts`)**:
   - *Issue*: Caught by `ErrorHandler.test.ts` — initializing `message = 'An unexpected server error occurred.'` caused `403` responses with empty `{}` payloads to fall through instead of displaying `'You do not have administrative permission...'`.
   - *Fix*: Initialized `message = ''` so each HTTP status switch branch emits its contextual message when no backend message is supplied.
9. **Missing Accessible Form IDs (`InputField.tsx`, `SelectField.tsx`, `TextareaField.tsx`)**:
   - *Issue*: Discovered by Playwright E2E tests on `AdminUsersPage` — components without `name` props left `htmlFor` / `id` `undefined`, breaking label-to-input focus and screen-reader binding.
   - *Fix*: Added `React.useId()` fallbacks (`id || props.name || generatedId`) across all three form primitives.
10. **Strict TypeScript, ESLint & UI Alignment**:
    - Fixed `DataTable` pagination props in `AdminUsersPage.tsx` (`currentPage` / `pageSize`), department display-to-enum normalization in `EmployeeFormModal.tsx`, `HR_ROLES` guard on `Initiate Onboarding` in `OnboardingListPage.tsx`, `createdAt || timestamp` in `ApprovalsPage.tsx`, `@JsonProperty("isCompleted")` in `OnboardingDto`, `@JsonProperty("department"/"designation")` on `Payslip`, and eliminated all ESLint `@typescript-eslint/no-explicit-any` warnings across source and tests.
