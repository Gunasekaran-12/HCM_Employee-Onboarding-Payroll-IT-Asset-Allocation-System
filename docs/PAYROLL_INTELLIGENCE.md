# Payroll Intelligence & What-If Simulation Engine

## Objectives (`PayrollIntelligenceService`)
Prevents payroll errors, accidental salary spikes, and excessive deductions prior to disbursement while keeping **100% human Finance approval control** (zero auto-approval or autonomous payout commits).

## Capabilities
1. **What-If Compensation Simulator (`POST /api/v1/intelligence/payroll/simulate`)**:
   - Reuses `PayrollCalculatorService.calculateFromComponents(...)` with `BigDecimal` (`HALF_UP`) math.
   - Compares proposed Basic/HRA/Allowances/Bonus/PF/PT/TDS against current `EmployeeSalaryHistory`.
   - Persists immutable `PayrollSimulation` rows with `currentNet`, `simulatedNet`, `deltaNet`, `variancePercent`, and plain-English explanation.
2. **Automatic Variance & Anomaly Guardrails**:
   - Invoked automatically inside `PayrollService.configureEmployeeSalary(...)` and `PayrollService.processRun(...)`:
     - **`>= 15%` Net Salary Swing**: Creates `PayrollVarianceAlert` (`SALARY_SPIKE` or `NET_VARIANCE`, marked `CRITICAL` at `>= 30%`).
     - **`> 40%` Deduction Ratio**: Flags `UNUSUAL_DEDUCTION` when `totalDeductions / grossSalary > 0.40`.
   - Emits an idempotent `PAYROLL_VARIANCE_DETECTED` event into `domain_events_outbox` and assigns `PENDING_FINANCE_REVIEW` until acknowledged by Finance (`POST /api/v1/intelligence/payroll/alerts/{id}/acknowledge`).
