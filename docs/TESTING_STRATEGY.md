# HCM Platform — Testing Strategy (Phase 1)

## 1. Testing Pyramid & Mandatory Coverage

1. **Backend Unit Tests (JUnit 5 + Mockito)**:
   - `PayrollCalculatorServiceTest`: Exact `BigDecimal` earnings/deductions/net calculations, rounding (`HALF_UP`), negative/zero input rejection.
   - `JwtTokenProviderTest`: Signature validation, expired token rejection, issuer/audience checks, claim extraction.
   - `AuthServiceTest`: Account lockout after 5 failed attempts, refresh token rotation, refresh token reuse family revocation.

2. **Backend Integration & Security Tests (Spring Boot Test + MockMvc)**:
   - **Authentication Lifecycle**: Login success, invalid credentials, lockout, token refresh rotation, reuse detection, logout, revoked refresh token, password change & reset.
   - **Authorization & Cross-User Isolation**: Explicit negative (`403 Forbidden` / `401 Unauthorized`) checks verifying `EMPLOYEE` cannot access admin/HR/finance/IT endpoints or another employee's payslip/profile.
   - **Employee & Onboarding**: Creation, duplicate email/code rejection (`409`), bean validation (`400`), task completion, HR approval creating employee, unauthorized approval rejection.
   - **Payroll**: Duplicate period/employee prevention, approved payroll immutability, salary history preservation, PDF stream verification (`application/pdf`).
   - **IT Assets**: Creation, allocation, simultaneous double-allocation prevention, return workflow, maintenance status transitions.
   - **Approvals & Audit**: Authorized approve/reject, invalid state transition rejection, audit log persistence.
   - **Flyway & DB Constraints**: Schema migration validation on clean test database.

3. **Frontend Unit & Component Tests (Vitest + React Testing Library)**:
   - Form validation (Login, Employee, Salary Structure, Asset Allocation).
   - Error normalizer, INR currency formatters, DataTable pagination/sorting, RoleGuard access control, Payslip modal, Auth session refresh handling.

4. **End-to-End Workflows (Playwright)**:
   - Automated browser verification across the full 15-step enterprise journey (Admin creates HR user → HR onboards & approves employee → Finance configures salary & approves payroll → Employee views payslip → IT creates, allocates, and returns asset → Admin views audit history).

---

## 2. Test Isolation & Data Safety Rules
- Unit and integration tests run under the `test` Spring profile (`application-test.yml`) against an isolated test schema/database — **never** against `dev` (`hcm_db`) or `prod` databases.
- Failed tests will never be disabled or bypassed; all application bugs discovered during testing will be fixed and documented in `docs/BUG_FIX_REPORT.md`.
