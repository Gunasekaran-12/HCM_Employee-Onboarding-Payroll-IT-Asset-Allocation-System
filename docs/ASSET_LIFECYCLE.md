# IT Asset Lifecycle Intelligence & Asset-Gated Exit Recovery

## Architecture (`AssetIntelligenceService` & `EmployeeMobilityService`)
1. **Straight-Line Depreciation Ledger (`asset_depreciation_ledger`)**:
   - `monthlyDepreciation = (purchaseCost - salvageValue) / usefulLifeMonths` (default 36 months).
   - Calculates `accumulatedDepreciation` from elapsed months since `purchaseDate` and `currentBookValue = max(salvageValue, purchaseCost - accumulatedDepreciation)`.
2. **Warranty Expiry & Repair TCO Telemetry**:
   - Flags `EXPIRED` and `EXPIRING_SOON` (`<= 60 days` remaining) and emits deduplicated `ASSET_WARRANTY_EXPIRING` outbox events (`WARRANTY-{assetId}-{warrantyExpiry}`).
   - Aggregates historical `asset_maintenance` tickets into `totalCostOfOwnership = purchaseCost + sum(repairCost)` and advises replacement review when repairs exceed `30%` of purchase cost.
3. **Mandatory Asset-Gated Exit Workflow (`asset_exit_recoveries`)**:
   - `POST /api/v1/employees/{id}/exits` queries active allocated hardware and creates `PENDING_RETURN` recovery rows while placing the employee in `NOTICE_PERIOD` (`assetClearanceStatus = BLOCKED`).
   - `POST /api/v1/employees/exits/{exitId}/complete` blocks exit finalization (`409 Conflict`) while unreturned hardware exists unless an executive supplies an explicit `clearanceExceptionReason` (fully audited with before/after diff).
