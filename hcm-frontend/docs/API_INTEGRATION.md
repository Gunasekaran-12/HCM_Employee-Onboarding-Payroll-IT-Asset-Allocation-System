# HCM API Integration & Contract Specification

## 1. Executive Summary & Backend Discovery Audit

A comprehensive static analysis and codebase inspection of the backend workspace was executed on October 28, 2026.

### Discovered Backend Environment
- **Primary Backend Location**: `backend/`
  - **Build File**: `backend/pom.xml`
  - **Framework Version**: Spring Boot `4.1.0-M4` (Java 17 target, running on JDK 23)
  - **Root Package**: `com.guna.backend`
  - **Core Dependencies**:
    - `org.springframework.boot:spring-boot-starter-data-jpa`
    - `org.springframework.boot:spring-boot-starter-security`
    - `org.springframework.boot:spring-boot-starter-webmvc`
    - `com.mysql:mysql-connector-j`
    - `org.projectlombok:lombok`
  - **Secondary Folder**: `backend/backend/` (Spring Boot 4.1.2 template with VMware Tanzu Governance starter references).
  - **Database Service**: MySQL is active on port `3306`.
  - **Application Properties**: `backend/src/main/resources/application.properties` specifies `spring.application.name=backend`. No datasource credentials or port overrides are configured.

### Current Endpoint Status & Gaps
- **Discovered REST Controllers**: **None (0 controllers implemented in backend codebase)**.
- **Discovered Entities/DTOs**: **None**.
- **Discovered Security/JWT Filters**: **Default Spring Security Starter only** (all endpoints protected by default HTTP Basic authentication; no custom JWT filter, login endpoints, or CORS configurations are currently authored).
- **Discovered Database Migrations**: **None**.

### Integration Strategy
The frontend `hcm-frontend` specifies the exact, standardized REST contracts across all modules (`/api/auth`, `/api/employees`, `/api/onboarding`, `/api/payroll`, `/api/assets`, `/api/approvals`, `/api/reports`, `/api/dashboard`, `/api/notifications`, `/api/profile`). The frontend client implements full Axios interceptors, JWT authorization headers, standard error payload normalization (`ApiError`), TanStack Query hooks, loading/empty/error states, and graceful network failure recovery.

---

## 2. Standardized Endpoint Contract Specifications

All API endpoints are structured around standard enterprise HTTP semantics, JSON payloads, and standard response wrappers.

### Base URL
- Development Default: `http://localhost:8080/api` (configured via `VITE_API_BASE_URL` with Vite reverse proxy `/api` fallback).

### Standard Response Envelope Format
```json
{
  "success": true,
  "message": "Operation completed successfully",
  "data": { ... },
  "timestamp": "2026-10-28T12:00:00Z"
}
```

### Standard Error Response Format
```json
{
  "timestamp": "2026-10-28T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Detailed error explanation",
  "validationErrors": [
    {
      "field": "email",
      "message": "Invalid email address format"
    }
  ],
  "path": "/api/employees"
}
```

---

## 3. Discovered Modules & Required Endpoint Contracts

### Module A: Authentication & User Profile (`/api/auth`, `/api/profile`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `POST` | `/api/auth/login` | Authenticate user credentials & issue JWT | `{ email, password }` | Public | `authService.login` |
| `POST` | `/api/auth/logout` | Revoke session/token | None | Authenticated | `authService.logout` |
| `GET` | `/api/auth/me` | Retrieve authenticated identity and roles | Headers: `Authorization: Bearer <token>` | Authenticated | `authService.getCurrentUser` |
| `GET` | `/api/profile` | Current employee profile details | Headers: `Authorization: Bearer <token>` | Authenticated | `profileService.getProfile` |
| `PUT` | `/api/profile` | Update contact & personal details | Profile update payload | Authenticated | `profileService.updateProfile` |

### Module B: Employee Management (`/api/employees`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/employees` | Search and list employees with pagination | `page`, `size`, `search`, `department`, `status`, `sort` | ADMIN, HR, FINANCE | `employeeService.getAll` |
| `GET` | `/api/employees/:id` | Get single employee details | Path variable `id` | ADMIN, HR, FINANCE, EMPLOYEE (Self) | `employeeService.getById` |
| `POST` | `/api/employees` | Create a new employee | `CreateEmployeeDto` | ADMIN, HR | `employeeService.create` |
| `PUT` | `/api/employees/:id` | Update employee information | `UpdateEmployeeDto` | ADMIN, HR | `employeeService.update` |
| `PATCH` | `/api/employees/:id/status` | Update employment status | `{ status, reason }` | ADMIN, HR | `employeeService.updateStatus` |
| `DELETE` | `/api/employees/:id` | Soft delete or terminate employee | Path variable `id` | ADMIN | `employeeService.delete` |

### Module C: Onboarding Workflow (`/api/onboarding`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/onboarding` | List onboarding candidates & workflows | `page`, `size`, `status` | ADMIN, HR | `onboardingService.getAll` |
| `GET` | `/api/onboarding/:id` | Get candidate onboarding checklist & tasks | Path variable `id` | ADMIN, HR, IT, FINANCE | `onboardingService.getById` |
| `POST` | `/api/onboarding` | Initiate onboarding for hired candidate | `CreateOnboardingDto` | ADMIN, HR | `onboardingService.initiate` |
| `PATCH` | `/api/onboarding/tasks/:taskId` | Update individual onboarding task | `{ status: "COMPLETED" \| "IN_PROGRESS", notes }` | ADMIN, HR, IT, FINANCE | `onboardingService.updateTask` |
| `POST` | `/api/onboarding/:id/approve` | HR/Management final onboarding sign-off | `{ notes }` | ADMIN, HR | `onboardingService.approve` |

### Module D: Payroll Management (`/api/payroll`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/payroll/runs` | List payroll processing runs | `period`, `status`, `page`, `size` | ADMIN, FINANCE | `payrollService.getRuns` |
| `GET` | `/api/payroll/records` | List employee payroll line items | `period`, `department`, `employeeId`, `page`, `size` | ADMIN, FINANCE, EMPLOYEE (Self) | `payrollService.getRecords` |
| `POST` | `/api/payroll/runs` | Initiate new payroll period calculation | `{ period: "YYYY-MM", notes }` | ADMIN, FINANCE | `payrollService.createRun` |
| `POST` | `/api/payroll/runs/:id/process` | Execute calculation on backend | Path variable `id` | ADMIN, FINANCE | `payrollService.processRun` |
| `POST` | `/api/payroll/runs/:id/approve` | Approve payroll run | `{ comments }` | ADMIN, FINANCE | `payrollService.approveRun` |
| `GET` | `/api/payroll/payslips/:id` | Retrieve payslip details | Path variable `id` | Authenticated (Authorized) | `payrollService.getPayslip` |
| `GET` | `/api/payroll/payslips/:id/download` | Download backend generated PDF payslip | Path variable `id` | Authenticated (Authorized) | `payrollService.downloadPayslip` |

### Module E: IT Asset Allocation (`/api/assets`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/assets` | Query asset inventory with filters | `type`, `status`, `search`, `page`, `size` | ADMIN, IT | `assetService.getAll` |
| `GET` | `/api/assets/:id` | Asset details and allocation history | Path variable `id` | ADMIN, IT | `assetService.getById` |
| `POST` | `/api/assets` | Register new hardware/software asset | `CreateAssetDto` | ADMIN, IT | `assetService.create` |
| `POST` | `/api/assets/:id/allocate` | Allocate asset to employee | `{ employeeId, notes, expectedReturnDate }` | ADMIN, IT | `assetService.allocate` |
| `POST` | `/api/assets/:id/return` | Return asset from employee | `{ condition, returnNotes }` | ADMIN, IT | `assetService.returnAsset` |
| `PATCH` | `/api/assets/:id/maintenance` | Mark asset in maintenance/repair | `{ status, notes }` | ADMIN, IT | `assetService.updateMaintenance` |

### Module F: Approvals & Audit History (`/api/approvals`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/approvals/pending` | Unified list of items awaiting approval | `type` (ONBOARDING, PAYROLL, ASSET), `page`, `size` | ADMIN, HR, FINANCE, IT | `approvalService.getPending` |
| `POST` | `/api/approvals/:id/action` | Perform approval or rejection | `{ action: "APPROVE" \| "REJECT", reason }` | ADMIN, Authorized Role | `approvalService.act` |
| `GET` | `/api/approvals/history` | Historical audit trail of actions | `entityType`, `entityId`, `page`, `size` | ADMIN, HR, FINANCE, IT | `approvalService.getAuditTrail` |

### Module G: Dashboard & Analytics (`/api/dashboard/stats`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/dashboard/stats` | Executive KPI metrics & departmental breakdown | None | Authenticated | `dashboardService.getStats` |

### Module H: Reports & Exports (`/api/reports`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/reports/employees/export` | Stream CSV of employee directory | Filter query params | ADMIN, HR | `reportService.exportEmployees` |
| `GET` | `/api/reports/payroll/export` | Stream CSV of payroll summaries | `period` | ADMIN, FINANCE | `reportService.exportPayroll` |
| `GET` | `/api/reports/assets/export` | Stream CSV of asset allocations | Filter query params | ADMIN, IT | `reportService.exportAssets` |

### Module I: Notifications (`/api/notifications`)
| Method | Endpoint | Description | Request Body / Params | Required Role | Frontend Service |
|---|---|---|---|---|---|
| `GET` | `/api/notifications` | Current user notifications list | `unreadOnly=true\|false` | Authenticated | `notificationService.getAll` |
| `PATCH` | `/api/notifications/:id/read` | Mark single notification as read | Path variable `id` | Authenticated | `notificationService.markAsRead` |
| `PATCH` | `/api/notifications/read-all` | Mark all notifications as read | None | Authenticated | `notificationService.markAllAsRead` |

---

## 4. Verification and Error Handling Rules
1. If the Spring Boot backend server is offline or endpoints return `404 Not Found` / `500 Internal Server Error`, the UI will explicitly display actionable error states and connection diagnostics.
2. The UI never synthesizes fake successful API persistence when backend mutations fail.
3. Tokens are securely passed in the standard `Authorization: Bearer <jwt>` HTTP header.

