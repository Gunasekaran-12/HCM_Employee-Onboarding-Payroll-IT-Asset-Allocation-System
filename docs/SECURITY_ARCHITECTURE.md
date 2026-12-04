# Enterprise HCM Platform — Security Architecture

## 1. Authentication & Session Design
- **Stateless Short-Lived JWT Access Tokens**: Signed via HMAC-SHA256 (`JJWT 0.12.6`) with `15m` default TTL, `iss`, `aud`, `jti`, `uid`, and sorted `roles` claims.
- **In-Memory Frontend Token Storage**: `hcm-frontend/src/utils/storage.ts` holds access tokens strictly in JavaScript module memory (`let inMemoryAccessToken`), eliminating `localStorage` JWT exposure to XSS.
- **HttpOnly Refresh Token Rotation + Reuse Detection**:
  - Refresh tokens are issued as `HttpOnly`, `SameSite=Lax` cookies (`hcm_refresh_token`) scoped to `/api/v1/auth` and stored in `refresh_tokens` strictly as **SHA-256 hashes**.
  - Calling `POST /api/v1/auth/refresh` atomically marks the previous token revoked and issues a new token under the same `family_id`.
  - If a previously rotated/revoked token is replayed, `AuthService` immediately revokes the entire `family_id` (`REFRESH_TOKEN_REUSE_DETECTED`) and returns `401 Unauthorized`.
- **Account Lockout & Rate Limiting**:
  - `5` consecutive invalid passwords lock the account for `15 minutes` (returning HTTP `423 Locked`).
  - `AuthRateLimitFilter` enforces a sliding `60 requests/min` per client IP window on `/api/v1/auth/login`, `/api/v1/auth/forgot-password`, and `/api/v1/auth/reset-password` (returning HTTP `429 Too Many Requests`).

## 2. Role-Based Access Control (8 Roles) & Isolation
1. `SUPER_ADMIN` — System & user governance (`/api/v1/admin/users/**`, `/actuator/**`), full oversight.
2. `HR_ADMIN` — Full employee directory, onboarding workflows, document verification.
3. `HR_MANAGER` — Employee lifecycle management & onboarding approvals.
4. `FINANCE_ADMIN` — Salary configuration, payroll cycle creation/calculation/approval.
5. `FINANCE_MANAGER` — Payroll review & approval.
6. `IT_ADMIN` — Full IT asset inventory, allocations, maintenance, asset approvals.
7. `IT_SUPPORT` — Hardware registration, allocations, returns, onboarding IT tasks.
8. `EMPLOYEE` — Strictly isolated self-service access (own employee profile, own payslips, own allocated assets).

Cross-tenant/cross-user checks enforce `403 Forbidden` whenever an `EMPLOYEE` attempts to inspect another employee's record, documents, salary history, or payslips, or when a department admin tries to sign off approvals outside their domain scope.

## 3. Data Privacy, Transport Headers & Secret Hygiene
- **PII Masking (`MaskingUtil`)**: PAN (`XXXXXX234F`), Aadhaar (`XXXX-XXXX-9012`), and Bank Account (`XXXX5678`) are masked in directory/non-self responses; owning employees view unmasked details on `/api/v1/profile`.
- **HTTP Security Headers**: Spring Security configures `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`, and strict CSP headers.
- **Externalized Secrets**: All database credentials and `JWT_SECRET` resolve strictly from environment variables (`${DB_PASSWORD}`, `${ORACLE_DB_PASSWORD}`, `${JWT_SECRET}`). Zero production secrets are committed to source control.
