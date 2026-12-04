# Enterprise HCM Implementation Roadmap (Phases 1–15)

| Phase | Scope | Verification Gate |
| :--- | :--- | :--- |
| **Phase 1** | Audit repo + `ORACLE FORMS OVERVIEW.pdf`, establish roadmap & architecture docs | 5 Phase 1 docs created cleanly |
| **Phase 2** | Oracle + MySQL Flyway `V3` schema (Control Tower, Payroll Intel, Asset Intel, Skills Intel, Compliance Chain, Outbox) + Oracle DDL mirror | `mvn -f backend/pom.xml test` (`ddl-auto: validate`) |
| **Phase 3** | 10 Oracle PL/SQL Packages (`PKG_HCM_*`), immutability triggers, indexes, migration guide, PL/SQL test runner | SQL/PLSQL syntax & structure verified; live compilation requires Oracle DB |
| **Phase 4** | 12 Oracle Forms 12c XML sources -> `frmxmlv.bat` & `frmxml2f.bat` binary `.fmb`/`.mmb`/`.olb` + `.pll` + `formsweb.cfg`/`default.env` + `compile_forms.ps1` | Verified `XML2Forms` conversion exit 0 cleanly |
| **Phase 5–6** | Correlation ID filter, tamper-evident audit chain, Employee transfers/promotions/asset-gated exit endpoints | `mvn test` passes |
| **Phase 7–12** | Control Tower Readiness Engine, Payroll Simulator & Variance Alerts, Asset Depreciation & Exit Recovery, Skills Matrix & Gap Advisor, Compliance Evidence Center, Transactional Outbox Dispatcher | Backend compilation + unit/integration tests pass |
| **Phase 13** | React Enterprise UI (`LifecycleControlTowerPage`, `PayrollIntelligencePage`, `AssetIntelligencePage`, `WorkforceIntelligencePage`, `ComplianceCenterPage`, Transfers/Exits UI) | `npm run typecheck`, `npm run lint`, `npm run build` |
| **Phase 14** | Backend JUnit/MockMvc security, concurrency & engine tests; Frontend Vitest & Chrome Playwright E2E tests | 0 test failures across Maven, Vitest, Playwright |
| **Phase 15** | Complete 15+ documentation deliverables, threat model, ER/architecture diagrams, final honest acceptance report | Full re-verification of all suites after last edit |

