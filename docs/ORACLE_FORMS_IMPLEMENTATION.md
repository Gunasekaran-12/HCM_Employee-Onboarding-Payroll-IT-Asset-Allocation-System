# Oracle Forms 12c / 14c Implementation Guide

## 1. Alignment with Oracle Forms Overview
Designed against **Oracle Forms Developer 12c / 14.1.2 & Fusion Middleware Forms Services**:
- **Standardized Object Library**: `oracle/libraries/HCM_STANDARDS.olb` (built from `HCM_STANDARDS_olb.xml`) defines shared visual attributes, canvas layouts, and enterprise buttons.
- **Role-Aware Menu Module**: `oracle/menus/HCM_MAIN_MENU.mmb` integrates directly with Form navigation and `PKG_HCM_SECURITY`.
- **Modular Screens (12 Forms)**:
  1. `HCM_LOGIN.fmb` — Database/OAM SSO credential entry and session context binding
  2. `HCM_MAIN_MENU.fmb` — Enterprise workspace launcher
  3. `EMPLOYEE_MASTER.fmb` — Employee CRUD, LOV (`RG_DEPARTMENTS`), masking, transfer actions
  4. `EMPLOYEE_ONBOARDING.fmb` — Checklist progression, SLA inspection, HR sign-off
  5. `PAYROLL_MASTER.fmb` — Salary structure templates and employee pay configuration
  6. `PAYROLL_PROCESSING.fmb` — Period run initiation, batch compute, Finance approval trigger
  7. `ASSET_MASTER.fmb` — Asset inventory registration (`RG_ASSET_CATS`) and depreciation ledger
  8. `ASSET_ALLOCATION.fmb` — Hardware issue/return (`RG_ACTIVE_EMP`) and exit recovery checks
  9. `APPROVAL_CENTER.fmb` — Centralized pending approval queue across HR/Finance/IT
  10. `HCM_AUDIT_VIEWER.fmb` — Read-only SHA-256 chained audit ledger & integrity inspection
  11. `WORKFORCE_SKILLS.fmb` — Employee competency profiles & opportunity fit scoring
  12. `LIFECYCLE_CONTROL_TOWER.fmb` — SLA alerts, readiness scorecards, and dependency blockers

## 2. Offline Validation vs Database-Connected Runtime Compilation
All XML sources under `oracle/forms/xml/` were verified locally using installed Oracle Forms 14.1.2 tooling (`C:\Oracle\Middleware\Oracle_Home`):
- `frmxmlv.bat`: Validated all 14 XML module definitions against Oracle `forms.xsd` (30-character identifier constraint, `DMLDataName`, `ColumnDataType`).
- `frmxml2f.bat`: Generated all 14 genuine binary `.olb`, `.mmb`, and `.fmb` files under `oracle/forms/**`, `oracle/menus/`, and `oracle/libraries/`.
- `frmcmp.exe` (`.fmb/.mmb -> .fmx/.mmx`): **Requires a live Oracle Database connection (`userid=...`)** and WebLogic Forms Managed Server to compile runtime executables; no Oracle Database instance is running locally on this workstation, so `.fmx`/`.mmx` compilation scripts (`oracle/tests/compile_forms.ps1`) and deployment files (`oracle/deployment/formsweb.cfg`, `default.env`) are prepared for execution on an Oracle Fusion Middleware target host.
