# Enterprise HCM Platform — REST API Reference (`/api/v1`)

All endpoints (except `/api/v1/auth/login`, `/api/v1/auth/refresh`, `/api/v1/auth/forgot-password`, `/api/v1/auth/reset-password`, `/actuator/health/**`, and OpenAPI docs) require a valid short-lived Bearer JWT in the `Authorization` header.

Interactive OpenAPI 3 specification & Swagger UI (when `SWAGGER_ENABLED=true`):
- OpenAPI JSON: `GET /v3/api-docs`
- Swagger UI: `/swagger-ui.html`

Standard response envelope:
```json
{
  "success": true,
  "message": "Human-readable status",
  "data": {},
  "status": 200,
  "timestamp": "2026-12-03T10:00:00"
}
```

## 1. Authentication & Session Management (`/api/v1/auth`)
- `POST /api/v1/auth/login` — Authenticates email/password, returns access token (`15m` TTL) and sets `HttpOnly`, `SameSite=Lax` refresh cookie (`hcm_refresh_token`, `7d` TTL). Enforces 5-attempt account lockout (`15m`) and IP sliding-window rate limit (`60 req/min`).
- `POST /api/v1/auth/refresh` — Rotates the refresh token in cookie or request body and detects rotated token reuse (revoking the entire token family).
- `POST /api/v1/auth/logout` — Revokes the current refresh token and clears the `hcm_refresh_token` cookie.
- `POST /api/v1/auth/logout-all` — Revokes all active refresh tokens for the authenticated principal across all sessions/devices.
- `POST /api/v1/auth/change-password` — Validates current password, updates BCrypt hash, and revokes all active refresh tokens.
- `POST /api/v1/auth/forgot-password` — Generates a hashed single-use reset token (`15m` TTL) without leaking account existence.
- `POST /api/v1/auth/reset-password` — Consumes one-time reset token, unlocks account, resets password, and revokes active sessions.
- `GET /api/v1/auth/me` — Returns current user profile, primary role, and role list.

## 2. Admin User & Role Governance (`/api/v1/admin/users`, `SUPER_ADMIN` only)
- `GET /api/v1/admin/users?search=&page=0&size=20` — Paginated enterprise user list.
- `POST /api/v1/admin/users` — Provision new user with assigned RBAC role set (`201 Created`).
- `PUT /api/v1/admin/users/{id}/roles` — Update user role assignments.
- `PATCH /api/v1/admin/users/{id}/status` — Activate/deactivate or unlock a locked account.
- `GET /api/v1/admin/users/login-history?email=&page=0&size=20` — Security audit log of authentication successes and failures.

## 3. Organization Reference & Self Profile
- `GET /api/v1/departments` — List normalized enterprise departments.
- `GET /api/v1/departments/designations` — List corporate designations/ranks.
- `GET /api/v1/profile` — Retrieve current employee self-service profile (unmasked own PII).
- `PUT /api/v1/profile` — Update permitted contact details (`phone`) for authenticated user.

## 4. Employee Lifecycle & Documents (`/api/v1/employees`)
- `GET /api/v1/employees?search=&department=&designation=&status=&page=0&size=10` — Privileged directory search (HR, Finance, Admin, IT_ADMIN).
- `GET /api/v1/employees/{id}` — Returns unmasked PII only to owning employee (`self`), or masked PII (`XXXXXX1234`) to HR/Finance/Admin; denies cross-user access (`403`).
- `POST /api/v1/employees` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Create employee record (`409` on duplicate email).
- `PUT /api/v1/employees/{id}` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Update employee profile.
- `PATCH /api/v1/employees/{id}/status` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Transition status (`DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `ACTIVE`, `PROBATION`, `NOTICE_PERIOD`, `ON_LEAVE`, `INACTIVE`, `TERMINATED`) with history entry.
- `DELETE /api/v1/employees/{id}` (`SUPER_ADMIN`, `HR_ADMIN`) — Soft-deactivate/terminate employee record.
- `GET /api/v1/employees/{id}/history` — Lifecycle change history.
- `POST /api/v1/employees/{id}/documents` (`multipart/form-data`, PDF/PNG/JPEG `<= 5MB`) — Upload verification document.
- `GET /api/v1/employees/{id}/documents` — List uploaded documents.
- `PATCH /api/v1/employees/documents/{documentId}/verify` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Mark `VERIFIED` or `REJECTED`.
- `GET /api/v1/employees/documents/{documentId}/download` — Stream stored document bytes cleanly.

## 5. Onboarding Pipeline (`/api/v1/onboarding`)
- `GET /api/v1/onboarding?status=&page=0&size=10` — Paginated onboarding workflows.
- `GET /api/v1/onboarding/{id}` — Full candidate onboarding record + 10-step departmental task checklist.
- `POST /api/v1/onboarding` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Initiate workflow and auto-generate departmental checklist.
- `GET /api/v1/onboarding/tasks?onboardingId=` — List onboarding checklist items.
- `POST /api/v1/onboarding/tasks` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Append custom onboarding task.
- `PATCH /api/v1/onboarding/tasks/{taskId}` — Toggle task completion and recalculate workflow progress percentage.
- `POST /api/v1/onboarding/{id}/approve` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Complete onboarding & create/activate `Employee` record (`409` on duplicate approval).
- `POST /api/v1/onboarding/{id}/reject` (`SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`) — Reject candidate onboarding with reason.

## 6. Payroll & Compensation (`/api/v1/payroll`)
- `GET /api/v1/payroll/structures` — List active salary bands/structures.
- `POST /api/v1/payroll/structures` (`SUPER_ADMIN`, `FINANCE_ADMIN`) — Create salary band formula.
- `POST /api/v1/payroll/salaries` (`SUPER_ADMIN`, `FINANCE_ADMIN`) — Assign/update employee compensation (`BigDecimal`, closes previous row cleanly to preserve history).
- `GET /api/v1/payroll/salaries/{employeeId}/history` — Compensation history (Finance/Admin/HR_ADMIN or `self` only).
- `GET /api/v1/payroll/runs?page=0&size=10` — List payroll runs (`FINANCE_*` / `SUPER_ADMIN`).
- `GET /api/v1/payroll/runs/{id}` — Retrieve run details.
- `POST /api/v1/payroll/runs` (`SUPER_ADMIN`, `FINANCE_ADMIN`) — Initialize `DRAFT` payroll cycle for `YYYY-MM` (`409` if duplicate period).
- `POST /api/v1/payroll/runs/{id}/process` (`SUPER_ADMIN`, `FINANCE_ADMIN`) — Execute `BigDecimal` (`HALF_UP`) salary calculations (`409` if already `APPROVED`/`PAID`).
- `POST /api/v1/payroll/runs/{id}/approve` (`SUPER_ADMIN`, `FINANCE_ADMIN`, `FINANCE_MANAGER`) — Approve run & release immutable payslips.
- `POST /api/v1/payroll/runs/{id}/reject` — Reject draft/processing run.
- `GET /api/v1/payroll/payslips` (alias `/api/v1/payroll/records`) — Finance/Admin view all; `EMPLOYEE` isolated strictly to own payslips.
- `GET /api/v1/payroll/payslips/{id}` — Single payslip detail (cross-user access blocked with `403`).
- `GET /api/v1/payroll/payslips/{id}/download` — Streams generated OpenPDF payslip (`application/pdf`).

## 7. IT Asset Inventory & Custody (`/api/v1/assets`)
- `GET /api/v1/assets/categories` — List IT hardware/software categories.
- `GET /api/v1/assets?search=&type=&status=&page=0&size=10` — IT/Admin see inventory; `EMPLOYEE` sees only allocated assets.
- `GET /api/v1/assets/{id}` — Asset detail + allocation/maintenance history (`403` for unrelated employee).
- `POST /api/v1/assets` (`SUPER_ADMIN`, `IT_ADMIN`, `IT_SUPPORT`) — Register asset (`409` on duplicate tag/serial).
- `POST /api/v1/assets/{id}/allocate` (and `POST /api/v1/assets/allocate`) — Row-locked (`PESSIMISTIC_WRITE`) + optimistic `@Version` allocation (`409` on double allocation).
- `POST /api/v1/assets/{id}/return` — Return asset; `DAMAGED` marks damaged, `sendToMaintenance=true` sets `UNDER_MAINTENANCE`.
- `GET /api/v1/assets/{id}/history` — Full custody & return log.
- `GET /api/v1/assets/{id}/maintenance` / `POST /api/v1/assets/{id}/maintenance` — Create & view maintenance tickets (`UNDER_MAINTENANCE`).
- `PATCH /api/v1/assets/maintenance/{maintenanceId}/complete` — Close repair ticket & transition asset back to `AVAILABLE`.

## 8. Approvals, Notifications, Dashboard & Reports
- `GET /api/v1/approvals/pending?category=&page=0&size=10` & `GET /api/v1/approvals`
- `POST /api/v1/approvals` — Submit governance approval request.
- `POST /api/v1/approvals/{id}/{approve,reject,action}` — Scoped decision authorization (`HR_*` -> Onboarding, `FINANCE_*` -> Payroll, `IT_ADMIN` -> Assets, `SUPER_ADMIN` -> All).
- `GET /api/v1/approvals/{id}/history` & `GET /api/v1/approvals/audit-trail`
- `GET /api/v1/notifications`, `PATCH /api/v1/notifications/{id}/read`, `PATCH /api/v1/notifications/read-all`
- `GET /api/v1/dashboard/{stats,admin,hr,finance,it,employee}`
- `GET /api/v1/reports/{employees,payroll,assets}/export` — Role-authorized CSV exports.

## 9. Employee Mobility, Exits & Lifecycle Control Tower (V3)
- `GET /api/v1/employees/{id}/transfers` & `POST /api/v1/employees/{id}/transfers` — Initiate transfer/promotion (`approveImmediately` optional).
- `POST /api/v1/employees/transfers/{transferId}/approve` — Execute pending transfer & record before/after audit diff.
- `GET /api/v1/employees/exits`, `GET /api/v1/employees/{id}/exits`, `POST /api/v1/employees/{id}/exits` — Asset-gated separation initiation (`assetClearanceStatus=BLOCKED` if hardware held).
- `PATCH /api/v1/employees/exits/{exitId}/recoveries/{assetId}` — Mark exit hardware `RETURNED`/`LOST`/`DAMAGED`/`WRITTEN_OFF`.
- `POST /api/v1/employees/exits/{exitId}/complete` — Finalize separation (`409` while hardware pending unless authorized `clearanceExceptionReason` provided).
- `GET /api/v1/lifecycle/overview` & `GET /api/v1/lifecycle/onboarding/{onboardingId}` — Control Tower readiness scorecards (0–100), overdue SLAs, and department blockers.
- `POST /api/v1/lifecycle/dependencies`, `PATCH /api/v1/lifecycle/tasks/{taskId}/block`, `POST /api/v1/lifecycle/recalculate`.

## 10. Intelligence Engines (`/api/v1/intelligence`, V3)
- `GET /api/v1/intelligence/payroll/overview` — Pending variance alerts (`>=15%` or `>40%` deduction) and simulations.
- `POST /api/v1/intelligence/payroll/simulate` — Before/after net pay simulation (`Requires Finance Review` badge when variance >= 15%).
- `POST /api/v1/intelligence/payroll/alerts/{alertId}/acknowledge` — Explicit human Finance sign-off.
- `GET /api/v1/intelligence/assets/overview` & `POST /api/v1/intelligence/assets/{assetId}/depreciation` — Book depreciation, repair TCO, and warranty expiry tracking.
- `GET /api/v1/intelligence/skills/{catalog,overview}`, `GET/POST /api/v1/intelligence/skills/employees/**`, `POST /api/v1/intelligence/skills/certifications`, `GET /api/v1/intelligence/skills/employees/{employeeId}/recommendations`.

## 11. Compliance Evidence Center & Transactional Outbox (`/api/v1/compliance`, V3)
- `GET /api/v1/compliance/logs?entityType=&action=&actor=&correlationId=&page=0&size=25` — Searchable diff-enabled audit trail.
- `GET /api/v1/compliance/verify-chain` — Cryptographic verification of SHA-256 chain integrity.
- `GET /api/v1/compliance/summary` & `GET /api/v1/compliance/export` — Ledger health summary + CSV download.
- `GET /api/v1/compliance/events`, `POST /api/v1/compliance/events/process`, `POST /api/v1/compliance/events/{id}/retry`.
