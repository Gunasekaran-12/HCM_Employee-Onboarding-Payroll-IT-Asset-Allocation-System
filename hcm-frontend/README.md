# HCM Enterprise Frontend

> **Employee Onboarding, Payroll & IT Asset Allocation System**  
> Modern enterprise-grade React application engineered with TypeScript, Vite, Tailwind CSS, TanStack Query, and React Router.

---

## 1. Project Overview

HCM Enterprise is a role-governed Human Capital Management web portal designed for mid-to-large enterprise workforce operations. It provides role-differentiated interfaces for **HR Management**, **Finance & Payroll Officers**, **IT Asset Administrators**, and **Employee Self-Service**.

### Core Enterprise Modules
- **Authentication & Role-Based Access Control (RBAC)**: Secure access tailored to `ADMIN`, `HR`, `FINANCE`, `IT`, and `EMPLOYEE` roles with protected route guards, 401 session expiration intercepts, and access-denied handling.
- **Employee Directory & Lifecycle Management**: Personnel roster with debounced full-text search, department and status filters, comprehensive profile detail sheets, pagination, and administrative state change dialogs.
- **Onboarding Workflow Pipeline**: Candidate provisioning lifecycle tracking with distinct task ownership across HR (agreements, background checks), IT (hardware provisioning, accounts), and Finance (tax forms, payroll setup) with signature sign-off.
- **Authoritative Payroll & Compensation Management**: Monthly disbursement cycles, salary structure displays, allowances (HRA, Special, Conveyance) and statutory deductions (PF, Professional Tax, TDS) in Indian Rupees (INR), and printable PDF payslip statements.
- **IT Hardware & Asset Custody**: Hardware barcode inventory management (MacBooks, ThinkPads, Monitors, Licenses), custody allocation to active employees, return condition inspections, and lifetime asset allocation history.
- **Centralized Approvals & Audit Trail**: High-visibility queue for multi-departmental approvals with rationale notes and compliance audit trails.
- **Executive Dashboard & Analytics**: Dynamic KPI indicators, department headcount breakdowns, and historical payroll expenditure trends visualised using Recharts.
- **Compliance Reports & Data Exports**: Filtered CSV data export engine for employee rosters, candidate pipelines, tax ledgers, and physical hardware audits.
- **Personnel Self-Service & Notifications**: Direct employee access to personal records, assigned device details, and monthly salary statements.

---

## 2. Architecture & Directory Layout

The application strictly adheres to modular domain separation:

```text
hcm-frontend/
├── public/                 # Static web assets and icons
├── src/
│   ├── app/                # Application bootstrapping, router definitions, and global providers
│   │   ├── App.tsx
│   │   ├── router.tsx
│   │   └── providers.tsx
│   ├── components/         # Standardized design system components
│   │   ├── common/         # Button, Badge, Card, Modal, ConfirmationDialog, Pagination, Breadcrumbs
│   │   ├── feedback/       # LoadingSkeleton, LoadingSpinner, EmptyState, ErrorBanner
│   │   ├── forms/          # InputField, SelectField, TextareaField, SearchInput
│   │   ├── layout/         # Sidebar, Header
│   │   └── tables/         # DataTable with sorting, pagination, and skeleton loading
│   ├── constants/          # Role definitions, department catalogs, and asset types
│   ├── features/           # Domain-specific interactive features and modals
│   │   ├── assets/         # RegisterAssetModal, AllocateAssetModal, ReturnAssetModal
│   │   ├── auth/           # AuthContext, ProtectedRoute, RoleGuard
│   │   ├── employees/      # EmployeeFormModal
│   │   ├── onboarding/     # InitiateOnboardingModal
│   │   └── payroll/        # CreatePayrollRunModal, PayslipModal
│   ├── hooks/              # Typed TanStack Query hooks with automatic cache invalidation
│   ├── layouts/            # AuthLayout (centered auth card) and DashboardLayout (sidebar + header shell)
│   ├── pages/              # Routed page components
│   │   ├── auth/           # LoginPage
│   │   ├── dashboard/      # DashboardPage
│   │   ├── employees/      # EmployeesListPage, EmployeeDetailPage
│   │   ├── onboarding/     # OnboardingListPage, OnboardingDetailPage
│   │   ├── payroll/        # PayrollPage
│   │   ├── assets/         # AssetsListPage, AssetDetailPage
│   │   ├── approvals/      # ApprovalsPage
│   │   ├── reports/        # ReportsPage
│   │   ├── profile/        # ProfilePage
│   │   └── errors/         # NotFoundPage, ForbiddenPage
│   ├── services/           # Centralized Axios client and typed endpoint services
│   │   ├── api/            # client.ts, error-handler.ts, auth, employee, payroll, etc.
│   ├── styles/             # Tailwind directives and base scrollbar styling
│   ├── test/               # Automated unit and integration test suite
│   ├── types/              # Domain TypeScript interfaces and API contract models
│   ├── utils/              # Currency (INR), date formatting, storage, and CSV exporters
│   └── main.tsx            # DOM root attachment
├── docs/                   # Architectural documentation
│   ├── API_INTEGRATION.md  # Discovered endpoint contracts and integration notes
│   └── IMPLEMENTATION_STATUS.md # Granular capability implementation matrix
├── .env.example            # Environment template
├── eslint.config.js        # ESLint flat config
├── package.json            # Scripts and dependencies
├── tailwind.config.js      # Enterprise palette and typography extensions
├── tsconfig.json           # TypeScript configuration
└── vite.config.ts          # Vite build config with path aliases and proxy
```

---

## 3. Technology Stack & Key Libraries

| Capability | Library / Technology | Version | Purpose |
|---|---|---|---|
| Framework & Language | React + TypeScript | 18.3.1 / 5.6.3 | Component architecture with strict typing |
| Build Tool | Vite | 6.0.3 | Fast HMR dev server and optimized Rollup production bundler |
| Styling System | Tailwind CSS | 3.4.16 | Cohesive enterprise design tokens and utility-first styling |
| Routing & RBAC | React Router | 6.28.0 | Declarative client-side routing and protected routes |
| HTTP Transport | Axios | 1.7.9 | Centralized client with JWT interceptors and error normalization |
| Server State | TanStack Query | 5.62.8 | Asynchronous caching, optimistic updates, and cache invalidation |
| Form Validation | React Hook Form + Zod | 7.54.1 / 3.24.1 | Schema validation with field-level server error mapping |
| Data Visualizations | Recharts | 2.15.0 | Responsive analytics charts (Headcount Bar, Spend Trend Area) |
| Enterprise Icons | Lucide React | 0.468.0 | Clean, modern iconography |
| Notifications | Sonner | 1.7.1 | Toast feedback system for operational alerts |
| Unit Testing | Vitest + RTL | 2.1.8 / 16.1.0 | Fast node-based component and utility testing |

---

## 4. Prerequisites & Environment Setup

- **Node.js**: `v20.x` or higher (verified on Node `v20.19.4`)
- **Package Manager**: `npm` `v10.x` or higher
- **Backend Service**: Spring Boot running on port `8080` (or configured via environment variable)

### Environment Configuration
The application reads the backend URL from `.env`:

```bash
# In hcm-frontend directory
cp .env.example .env
```

Default content of `.env`:
```env
VITE_API_BASE_URL=http://localhost:8080/api
```

---

## 5. Available Scripts & Verification

Execute all commands from inside the `hcm-frontend` folder:

```bash
cd hcm-frontend

# 1. Install dependencies
npm install

# 2. Launch Vite development server (starts on http://localhost:3000)
npm run dev

# 3. Execute TypeScript type checking
npm run typecheck

# 4. Run ESLint code quality checks
npm run lint

# 5. Run automated unit and integration tests
npm test

# 6. Build optimized production bundle
npm run build

# 7. Preview production build locally
npm run preview
```

---

## 6. Backend Integration & Current Status

During initial workspace inspection, the existing backend was audited:
- **Location**: `backend/`
- **Framework**: Spring Boot `4.1.0-M4` (`com.guna.backend`)
- **Controllers / Custom Endpoints**: None currently implemented in the backend skeleton.
- **Security**: Default Spring Security starter is present in classpath.

### How the Frontend Handles This
1. The frontend connects to the standard REST contract specified in `docs/API_INTEGRATION.md`.
2. When the backend service is offline or returns `404 Not Found` / `0 Network Error`, the frontend **never crashes or fakes successful mutations**. It displays an **informative Error Banner** detailing the connectivity issue, the targeted endpoint URL, and a retry button.
3. Once the Spring Boot controllers and JWT filters are created on the backend, the frontend seamlessly connects with zero code changes needed.

For complete endpoint specifications and feature-by-feature audits, consult:
- [`docs/API_INTEGRATION.md`](docs/API_INTEGRATION.md)
- [`docs/IMPLEMENTATION_STATUS.md`](docs/IMPLEMENTATION_STATUS.md)

---

## 7. Role-Based Navigation & Permissions Matrix

| Route | View Name | ADMIN | HR | FINANCE | IT | EMPLOYEE |
|---|---|:---:|:---:|:---:|:---:|:---:|
| `/dashboard` | Executive Overview | ✓ | ✓ | ✓ | ✓ | ✓ |
| `/employees` | Employee Directory | ✓ | ✓ | ✓ | — | — |
| `/employees/:id` | Employee Profile | ✓ | ✓ | ✓ | — | ✓ (Self) |
| `/onboarding` | Onboarding Pipeline | ✓ | ✓ | ✓ | ✓ | — |
| `/onboarding/:id` | Candidate Checklist | ✓ | ✓ | ✓ | ✓ | — |
| `/payroll` | Payroll Cycles & Ledger | ✓ | — | ✓ | — | ✓ (Own Payslips) |
| `/assets` | IT Hardware Inventory | ✓ | — | — | ✓ | ✓ (Own Assets) |
| `/assets/:id` | Asset Details & History | ✓ | — | — | ✓ | ✓ (Own Assets) |
| `/approvals` | Governance Approvals | ✓ | ✓ | ✓ | ✓ | — |
| `/reports` | CSV Compliance Exports | ✓ | ✓ | ✓ | ✓ | — |
| `/profile` | Personnel Self-Service | ✓ | ✓ | ✓ | ✓ | ✓ |

---

## 8. Troubleshooting & Common Questions

### 1. "Unable to connect to the HCM backend service"
**Cause**: The Spring Boot backend on `http://localhost:8080` is not yet running or listening.  
**Resolution**: Start your Spring Boot backend with `mvn spring-boot:run` in the `backend/` directory.

### 2. "CORS policy: No 'Access-Control-Allow-Origin' header is present"
**Cause**: Spring Security or WebMvc on the backend does not permit cross-origin requests from `http://localhost:3000`.  
**Resolution**: The frontend's `vite.config.ts` includes a reverse proxy on `/api` forwarding directly to `http://localhost:8080`. You can point `VITE_API_BASE_URL=/api` in `.env` to route through the Vite dev proxy and avoid browser CORS restrictions.
