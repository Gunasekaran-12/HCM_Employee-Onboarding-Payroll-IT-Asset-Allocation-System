# Project Overview — Oracle Enterprise HCM Platform

## 1. Executive Summary
The **Enterprise Human Capital Management (HCM) Platform** is a dual-tier, Oracle-aligned workforce, payroll, IT asset, and governance system unifying:
1. **Modern Cloud Web Stack**: Spring Boot 3.4.3 (Java 21/23), Spring Security (JWT + HttpOnly refresh cookie rotation + `X-Correlation-ID`), Flyway-versioned MySQL 8 / Oracle 23ai+ schema (42 tables), React 19 + strict TypeScript + Vite + Tailwind CSS + TanStack Query.
2. **Oracle Fusion Middleware 12c/14c Layer**: Genuine validated/compiled `.olb`, `.mmb`, `.fmb` Forms modules (`oracle/forms/`), 10 `PKG_HCM_*` PL/SQL packages (`oracle/database/packages/`), immutability triggers, performance indexes, and Forms Services deployment artifacts (`formsweb.cfg`, `default.env`).

## 2. Core + Differentiating Enterprise Capabilities
| Capability Area | Core Foundation (V1–V2) | Enterprise Intelligence & Lifecycle (V3) |
|---|---|---|
| Workforce & Mobility | Employee CRUD, masked PII, document upload/verify, history | Department transfers, promotions, asset-gated employee separation |
| Onboarding & Control Tower | 10-step onboarding workflow & HR sign-off | SLA breach tracking, prerequisite task dependencies, readiness score (0–100), department bottleneck breakdown |
| Payroll & FinOps | Salary structures, BigDecimal statutory calculator, PDF payslips, approval gate | What-if net pay simulation studio, automated `>=15%` variance & `>40%` deduction detection with Finance review lock |
| IT Asset Governance | Inventory, pessimistic-lock checkout/return, maintenance tracking | Straight-line monthly depreciation ledger, `<60d` warranty alerts, repair TCO analytics, mandatory exit recovery gate |
| Workforce Skills | N/A | Skills catalog, proficiency & certification tracking, department skill matrix, explainable skill-gap learning recommendations |
| Governance & Outbox | RBAC, audit logs, security rate limiting | `X-Correlation-ID` distributed tracing, before/after state diffs, SHA-256 tamper-evident audit chain, transactional `domain_events_outbox` |
