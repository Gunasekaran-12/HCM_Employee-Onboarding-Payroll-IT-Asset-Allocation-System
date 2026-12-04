# PL/SQL Package Architecture (`oracle/database/packages/`)

Ten domain-separated PL/SQL packages encapsulate transactional Oracle Database logic invoked by both Oracle Forms 12c/14c modules and enterprise batch jobs:

| Package | Script | Core Procedures / Functions |
|---|---|---|
| `PKG_HCM_AUDIT` | `01_pkg_hcm_audit.sql` | `record_event`, `record_with_diff`, `verify_chain_integrity` (DBMS_CRYPTO SHA-256 verification) |
| `PKG_HCM_SECURITY` | `02_pkg_hcm_security.sql` | `authenticate_user`, `check_role_permission`, `record_login_attempt`, `lock_user_account` |
| `PKG_HCM_EMPLOYEE` | `03_pkg_hcm_employee.sql` | `create_employee`, `initiate_transfer`, `approve_transfer`, `initiate_exit`, `complete_exit_clearance` |
| `PKG_HCM_ONBOARDING` | `04_pkg_hcm_onboarding.sql` | `initiate_onboarding`, `update_task_status`, `recalculate_progress`, `approve_onboarding` |
| `PKG_HCM_PAYROLL` | `05_pkg_hcm_payroll.sql` | `create_run`, `process_run`, `approve_run`, `recompute_employee_net` (`NUMBER(19,2)`) |
| `PKG_HCM_ASSET` | `06_pkg_hcm_asset.sql` | `allocate_asset` (`SELECT ... FOR UPDATE`), `return_asset`, `resolve_exit_recovery` |
| `PKG_HCM_APPROVAL` | `07_pkg_hcm_approval.sql` | `submit_request`, `approve_request`, `reject_request`, `get_pending_queue` |
| `PKG_HCM_LIFECYCLE` | `08_pkg_hcm_lifecycle.sql` | `sync_onboarding_stage`, `compute_readiness_score`, `add_task_dependency`, `detect_overdue_slas` |
| `PKG_HCM_INTELLIGENCE` | `09_pkg_hcm_intelligence.sql` | `detect_payroll_variance`, `run_payroll_simulation`, `compute_asset_depreciation`, `score_skill_match` |
| `PKG_HCM_REPORTS` | `10_pkg_hcm_reports.sql` | `get_workforce_kpis`, `get_payroll_period_summary`, `get_asset_tco_report` |

## Verification Scope Note
PL/SQL package syntax and regression harnesses (`oracle/database/tests/run_plsql_tests.sql`) were statically structured and reviewed against Oracle 19c/23ai conventions; **live database execution requires a provisioned Oracle Database instance** (`sqlplus` / port `1521`), which is not installed locally.
