# Enterprise HCM Platform — Security Verification Results

All security controls were verified through unit tests (`JwtTokenProviderTest`), MockMvc integration tests (`AuthSecurityIntegrationTest`, `RbacAndIsolationIntegrationTest`), Vitest auth storage tests (`AuthContext.test.tsx`), and browser E2E checks (`e2e/hcm.spec.ts`).

| Security Control | Verification Method | Verified Behavior | Status |
| :--- | :--- | :--- | :---: |
| **Short-Lived Signed JWT (`iss`/`aud`/`roles`)** | `JwtTokenProviderTest` | Rejects tampered signatures, expired tokens, wrong issuers, and empty signing keys | Verified |
| **In-Memory Frontend Access Tokens** | `AuthContext.test.tsx` | Confirms JWT stored strictly in JS memory (`window.localStorage.getItem('hcm_access_token') === null`) and cleared on `logoutAll` | Verified |
| **HttpOnly Refresh Cookie & Rotation** | `AuthSecurityIntegrationTest` | Login sets `HttpOnly` `hcm_refresh_token` cookie; `/auth/refresh` rotates token cleanly and sets a new cookie | Verified |
| **Refresh Token Reuse Detection** | `AuthSecurityIntegrationTest` | Replaying a rotated/revoked refresh token immediately returns `401` and revokes the entire token `family_id` | Verified |
| **Global Session Revocation (`/logout-all`)** | `AuthSecurityIntegrationTest` | `/api/v1/auth/logout-all` invalidates active session cookies across clients (`401` on subsequent refresh) | Verified |
| **Account Lockout Policy (5 Attempts)** | `AuthSecurityIntegrationTest` | 5 consecutive bad passwords trigger `423 Locked` even on subsequent valid password attempts | Verified |
| **Single-Use Password Reset Tokens** | `AuthSecurityIntegrationTest` | `/api/v1/auth/reset-password` resets hash once and rejects replay of the same token (`400 Bad Request`) | Verified |
| **IP Sliding-Window Rate Limiting** | `AuthSecurityIntegrationTest` | `AuthRateLimitFilter` blocks excessive auth endpoint traffic with HTTP `429 Too Many Requests` | Verified |
| **Unauthenticated Request Rejection** | `AuthSecurityIntegrationTest` & Playwright | Protected `/api/v1/**` returns JSON HTTP `401`; unauthenticated browser routes redirect to `/login` | Verified |
| **RBAC Privilege Boundaries (`403`)** | `RbacAndIsolationIntegrationTest` & Playwright | `EMPLOYEE` receives `403` on admin, employee directory, onboarding, payroll runs, and approvals; `HR_ADMIN` blocked from `PAYROLL` runs & approvals; `IT_SUPPORT` blocked from `/admin/users` | Verified |
| **Cross-User PII & Compensation Isolation** | `RbacAndIsolationIntegrationTest` | Authenticated `EMPLOYEE` can read own record/salary history (`200`) but receives `403` when requesting another employee's ID | Verified |
| **PII Masking (`PAN`, `Aadhaar`, Bank)** | `DomainWorkflowsIntegrationTest` | Employee creation & directory endpoints mask PAN (`XXXXXX234F`) rather than leaking raw values | Verified |
| **HTTP Security Response Headers** | `AuthSecurityIntegrationTest` | Confirmed `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, and `Content-Security-Policy` headers | Verified |
| **Error Payload Sanitization** | `RbacAndIsolationIntegrationTest` | Exceptions & invalid HTTP methods (`405`) return structured `ApiResponse` JSON without stack traces | Verified |
