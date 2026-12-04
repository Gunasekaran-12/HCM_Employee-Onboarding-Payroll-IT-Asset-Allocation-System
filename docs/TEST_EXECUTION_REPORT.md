# Automated Verification & Test Execution Report

## 1. Executed Checks & Exact Observed Results

| Suite | Command | Outcome | Observed Counts |
|---|---|---|---|
| **Backend Maven Suite** | `mvn -f backend/pom.xml test` | **PASS** | **33 run, 0 failures, 0 errors, 0 skipped** (Java 23.0.1, H2 MySQL-mode, Flyway V1–V3, Hibernate `ddl-auto: validate` on 42 tables) |
| **Backend Concurrency & Transactions** | Part of `ConcurrencyAndTransactionTest` | **PASS** | Multi-threaded `CountDownLatch` asset allocation race (`1` winner, `1` conflict), duplicate period guard (`ConflictException`) |
| **Intelligence, Lifecycle & Compliance** | Part of `IntelligenceEnginesAndLifecycleTest` | **PASS** | `X-Correlation-ID` propagation, SHA-256 tamper detection + restore verification, outbox idempotency/retry, dependency `409` gate, exit asset `409` clearance block + resolution, payroll simulation + variance acknowledgment, depreciation math, explainable skills match, RBAC `403` isolation |
| **Frontend TypeScript, Lint & Build** | `npm run typecheck; npm run lint; npm run build` | **PASS** | `tsc --noEmit` (0 errors), `eslint .` (0 errors), `vite build` (`dist/` bundled in 50.63s) |
| **Frontend Unit & UI Tests (Vitest)** | `cd hcm-frontend; npm test -- --run` | **PASS** | **8 test files, 35 tests passed (0 failed, 0 skipped)** |
| **End-to-End Browser Suite (Playwright Chrome)** | `cd hcm-frontend; npx playwright test` | **PASS** | **8 tests passed (25.1s)** against live `test`-profile Spring Boot (`http://localhost:8080`) + Vite (`http://localhost:3000`), including Control Tower, Payroll Simulation, Asset Health, Skills & Mobility, Compliance SHA-256 Chain, and `EMPLOYEE` `403` guard |
| **Oracle Forms 14.1.2 Validation & Binary Build** | `oracle/scripts/build_oracle_forms_binaries.ps1` | **PASS (Offline)** | **14 / 14 modules** validated via `frmxmlv.bat` against Oracle `forms.xsd` and compiled to binary `.olb` (1), `.mmb` (1), `.fmb` (12) via `frmxml2f.bat` |

## 2. Explicit Scope Boundaries & Missing Local Runtime Dependencies
- **Live Oracle Database (`1521` / `OracleService*`)**: Not installed locally on this Windows workstation. Therefore:
  - Oracle V1–V3 DDL, triggers, 10 `PKG_HCM_*` PL/SQL packages, and `oracle/database/tests/run_plsql_tests.sql` have **not** been compiled or executed against a live Oracle RDBMS instance.
  - `frmcmp.exe` compilation from binary `.fmb`/`.mmb` to runtime `.fmx`/`.mmx` and WebLogic `WLS_FORMS` (`9001`) deployment have **not** been executed locally because `frmcmp.exe` requires an active Oracle DB connection (`userid=...`) and WebLogic Managed Server domain.
- **Live Docker Engine**: Not running locally; container compose profiles (`dev`, `oracle`) were authored without live local Docker daemon execution.
- **Live MySQL `dev` Start Check**: `V3__enterprise_intelligence_and_events.sql` (MySQL) syntax was verified against H2 in `MODE=MySQL`; starting an existing MySQL `dev` schema against V3 requires clean Flyway V1–V3 migration execution.
