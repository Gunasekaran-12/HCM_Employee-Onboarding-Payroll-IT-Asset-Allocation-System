# Oracle Forms Developer 12c & Forms Services Requirements

Derived from *Oracle Forms Services & Oracle Forms Developer 12c Technical Overview (Jan 2016)* (`ORACLE FORMS OVERVIEW.pdf`) and verified against the local installation at `C:\Oracle\Middleware\Oracle_Home`.

## 1. Local Oracle Environment Verification

| Component | Path / Check | Status |
| :--- | :--- | :--- |
| Forms Developer & Compiler | `C:\Oracle\Middleware\Oracle_Home\bin\frmbld.exe`, `frmcmp.exe` | **Installed** |
| Forms JDAPI & XML2Forms Tools | `forms\java\frmjdapi.jar`, `jlib\frmxmltools.jar`, `forms\templates\scripts\frmxml2f.bat`, `frmxmlv.bat` | **Installed** |
| Standard Libraries | `forms\webutil.olb`, `webutil.pll`, `rp2rro.pll` | **Installed** |
| Oracle SQL*Plus Client | `C:\Oracle\Middleware\Oracle_Home\bin\sqlplus.exe` | **Installed** |
| Oracle Database Instance (`1521`) | Windows Services (`*Oracle*`) / Port `1521` | **Not Installed / Not Running** |
| WebLogic Forms Domain (`WLS_FORMS`) | `C:\Oracle\Middleware\Oracle_Home\user_projects` / Ports `7001`, `9001` | **Not Configured** |

## 2. Required Native Oracle Forms Modules (12 Forms + Library/Menu/Object Lib)

| Artifact | Purpose & Forms 12c Features Demonstrated |
| :--- | :--- |
| `HCM_STANDARDS.olb` | Reusable Object Library (visual attributes, alerts `ALT_CONFIRM` / `ALT_ERROR`, coordinate/font property classes, standard buttons) |
| `HCM_COMMON.pll` | Shared PL/SQL Program Unit library (correlation-tracked error alert handler, date/currency formatters, `PKG_HCM_SECURITY` role helper) |
| `HCM_MAIN_MENU.mmb` | Role-aware pulldown/popup Menu module calling `CALL_FORM` / `OPEN_FORM` with `PKG_HCM_SECURITY` authorization |
| `HCM_LOGIN.fmb` | Custom credential & role verification window, DB/app password verification, failed attempt lockout alert |
| `EMPLOYEE_MASTER.fmb` | Master-detail (`EMPLOYEES` -> `EMPLOYEE_DOCUMENTS`, `EMPLOYEE_HISTORY`, `EMPLOYEE_TRANSFERS`), Department/Designation LOVs & Record Groups, Tab Canvas |
| `EMPLOYEE_ONBOARDING.fmb` | Master-detail (`ONBOARDING_RECORDS` -> `ONBOARDING_TASKS`), progress triggers, readiness calculation call, HR approval alert & commit |
| `PAYROLL_MASTER.fmb` | Salary structure maintenance + `EMPLOYEE_SALARY_HISTORY` master-detail (`NUMBER(19,2)` format masks, `POST-CHANGE` variance check) |
| `PAYROLL_PROCESSING.fmb` | Period LOV, payroll batch trigger calling `PKG_HCM_PAYROLL`, duplicate check alert, Finance approval lock |
| `ASSET_MASTER.fmb` | Hardware/warranty inventory, Category LOV, repair/depreciation tab canvas |
| `ASSET_ALLOCATION.fmb` | Record locking (`LOCK_RECORD` / `FOR UPDATE NOWAIT`), employee LOV, active custody validation, damaged return routing |
| `APPROVAL_CENTER.fmb` | Scoped pending queue (`ONBOARDING`, `PAYROLL`, `ASSET`), role authority trigger validation, remarks alert, `APPROVAL_HISTORY` detail |
| `HCM_AUDIT_VIEWER.fmb` | Read-only Query-only (`INSERT_ALLOWED=NO`, `UPDATE_ALLOWED=NO`, `DELETE_ALLOWED=NO`) compliance evidence & correlation viewer |
| `WORKFORCE_SKILLS.fmb` | Master-detail (`EMPLOYEES` -> `EMPLOYEE_SKILLS`, `EMPLOYEE_CERTIFICATIONS`), Skill Catalog LOV, explainable gap lookup |
| `LIFECYCLE_CONTROL_TOWER.fmb` | Unified Employee Lifecycle status, readiness percentage, SLA overdue indicator, blocking department & exit clearance check |

## 3. Build & Compilation Boundaries
- **Verified locally**: XML Forms definitions validated against Oracle Forms 12c XSD via `frmxmlv.bat` and converted into genuine binary `.fmb` / `.mmb` / `.olb` files via Oracle's `frmxml2f.bat` (`oracle.forms.util.xmltools.XML2Forms`).
- **Requires target DB/WLS environment**: Compiling binary `.fmx` / `.plx` / `.mmx` via `frmcmp.exe` and serving via Forms Listener Servlet (`formsweb.cfg` + `default.env`) require a reachable Oracle Database (`hcm_app` schema with `V1`–`V3` and `PKG_HCM_*` compiled) and a configured WebLogic Forms Services domain.

