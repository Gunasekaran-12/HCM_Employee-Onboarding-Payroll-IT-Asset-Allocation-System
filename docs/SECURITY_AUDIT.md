# Enterprise HCM Security Audit & Hardening Plan

**Audit Date**: 2026-12-04

## 1. Verified Existing Controls
- **Authentication**: BCrypt (`strength=12`), 5-attempt lockout (`423 Locked`, 15m TTL), IP sliding-window rate limiter (`AuthRateLimitFilter`, 60 req/min -> `429`), single-use SHA-256 password reset tokens (`15m` TTL).
- **Session & JWT Security**: Access tokens strictly in JS memory (`storage.ts`), `15m` expiry, `iss`/`aud`/`roles` checks (`JwtTokenProvider`), `HttpOnly`, `SameSite=Lax` cookie refresh rotation (`hcm_refresh_token`) with SHA-256 persistence and reuse-detection family revocation.
- **Authorization & Isolation**: 8 RBAC roles enforced via `@PreAuthorize` + service ownership checks (`EMPLOYEE` isolated to own profile, payslips, and assigned assets).
- **Transport & Secrets**: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, CSP, sanitized `ApiResponse` exceptions, externalized `${DB_PASSWORD}` / `${JWT_SECRET}` (`DevJwtInitializer` strictly scoped to `@Profile("dev")`).

## 2. Residual Security Gaps Addressed in Modernization
1. **Audit Tamper Resistance & Correlation**: Add `X-Correlation-ID` MDC/filter propagation, before/after state capture (`previous_value`, `new_value`, `reason`), and sequential SHA-256 chaining (`checksum_sha256`) in `audit_logs` plus Oracle `BEFORE UPDATE OR DELETE` immutability triggers (`TRG_AUDIT_LOGS_IMMUTABLE`).
2. **Account Activation Gate**: Prevent activating employees until required onboarding security/compliance checks & HR approval complete.
3. **Asset Exit Recovery Enforcement**: Prevent closing an employee exit while mandatory unreturned/missing IT assets remain unresolved unless an authorized exception reason is recorded and audited.
4. **AI/Intelligence Guardrail**: Payroll variance alerts and Workforce skill recommendations are strictly advisory/explainable — no automated approval, payroll release, promotion, or termination decisions.
5. **Oracle Database Least Privilege**: Separate `hcm_app` application user grants from DBA privileges in `oracle/database/schema/00_users_and_grants.sql`.
6. **Concurrent Allocation & Financial Race Condition Testing**: Add automated multi-threaded / concurrent integration tests for IT asset double-allocation and duplicate payroll creation.

