# Application Threat Model & Mitigations

| Threat Category | Attack Vector | Implemented Defense |
|---|---|---|
| Broken Authentication & Session Hijack | Refresh token theft or replay | Short-lived HS512 access JWT (`15m`), opaque `HttpOnly` `SameSite=Lax` refresh cookie rotated on every refresh with reuse family revocation, `AuthRateLimitFilter` (5 failed logins -> 15m lockout; 60 req/min/IP). |
| Privilege Escalation (IDOR / Broken Function Auth) | `EMPLOYEE` querying `/api/v1/compliance/**`, `/api/v1/lifecycle/**`, or another employee's compensation | Class/method-level `@PreAuthorize` RBAC + ownership checks in `EmployeeService`, `PayrollService`, `AssetService`, and `WorkforceIntelligenceService`. |
| Audit Log Tampering | Silent DB modification/deletion of compliance records | SHA-256 hash chain (`prev_checksum_sha256 -> checksum_sha256`) + `verifyChainIntegrity()` endpoint (`GET /api/v1/compliance/verify-chain`) + Oracle `BEFORE UPDATE/DELETE` immutability triggers. |
| Race Conditions / Double Spend | Two IT staff allocating one laptop concurrently; duplicate monthly payroll runs | `PESSIMISTIC_WRITE` DB row lock (`AssetRepository.findByIdForUpdate`), `@Version` optimistic lock, unique period constraint in `payroll_runs`, verified via multi-threaded `ConcurrencyAndTransactionTest`. |
| Unaccounted Exit Asset Loss | Separating employees retaining laptops/credentials | Mandatory `AssetExitRecovery` checklist blocking `completeExitClearance()` (`HTTP 409`) until assets are returned or an explicit authorized exception reason is audited. |
| CSV Formula Injection | Malicious `=HYPERLINK(...)` payloads in exported reports | Prefix escaping of `=`, `+`, `-`, `@`, `\t`, `\r` in both `ReportController` and `AuditService.exportComplianceCsv`. |
| Opaque / Unchecked Automation | Autonomous AI approving payroll spikes or promotions | Intelligence engines produce explainable variance alerts (`PENDING_FINANCE_REVIEW`) and advisory skill-fit percentages only; human approval is strictly mandatory. |
