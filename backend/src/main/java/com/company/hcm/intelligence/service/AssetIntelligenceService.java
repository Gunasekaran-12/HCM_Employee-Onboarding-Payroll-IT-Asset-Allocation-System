package com.company.hcm.intelligence.service;

import com.company.hcm.assets.entity.Asset;
import com.company.hcm.assets.entity.AssetMaintenance;
import com.company.hcm.assets.repository.AssetExitRecoveryRepository;
import com.company.hcm.assets.repository.AssetMaintenanceRepository;
import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.integration.service.DomainEventService;
import com.company.hcm.intelligence.dto.IntelligenceDto;
import com.company.hcm.intelligence.entity.AssetDepreciationLedger;
import com.company.hcm.intelligence.repository.AssetDepreciationLedgerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AssetIntelligenceService {

    private static final int WARRANTY_WARNING_DAYS = 60;

    private final AssetRepository assetRepository;
    private final AssetMaintenanceRepository maintenanceRepository;
    private final AssetDepreciationLedgerRepository depreciationRepository;
    private final AssetExitRecoveryRepository exitRecoveryRepository;
    private final EmployeeRepository employeeRepository;
    private final DomainEventService domainEventService;
    private final AuditService auditService;

    @Transactional
    public IntelligenceDto.AssetHealthItem recalculateAssetDepreciation(
            String assetId,
            int usefulLifeMonths,
            BigDecimal salvageValue
    ) {
        if (usefulLifeMonths <= 0) {
            throw new BusinessException("Useful life must be at least 1 month.");
        }
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + assetId));

        AssetDepreciationLedger ledger = computeAndSaveLedger(asset, usefulLifeMonths, salvageValue);
        auditService.record("RECALCULATE_ASSET_DEPRECIATION", "ASSET_DEPRECIATION", ledger.getId(),
                "Recalculated depreciation for " + asset.getAssetTag() + ": Book Value INR " + ledger.getCurrentBookValue());
        return toHealthItem(asset, ledger);
    }

    @Transactional
    public IntelligenceDto.AssetIntelligenceOverview getOverview() {
        List<Asset> assets = assetRepository.findAll();
        LocalDate today = LocalDate.now();
        LocalDate warningCutoff = today.plusDays(WARRANTY_WARNING_DAYS);

        List<IntelligenceDto.AssetHealthItem> items = new ArrayList<>();
        BigDecimal totalPurchase = BigDecimal.ZERO;
        BigDecimal totalBook = BigDecimal.ZERO;
        BigDecimal totalAccDep = BigDecimal.ZERO;
        BigDecimal totalRepairSpend = BigDecimal.ZERO;
        long warrantyCount = 0;
        long highTcoCount = 0;

        for (Asset asset : assets) {
            AssetDepreciationLedger ledger = depreciationRepository.findByAssetId(asset.getId())
                    .orElseGet(() -> computeAndSaveLedger(asset, 36, BigDecimal.ZERO));

            IntelligenceDto.AssetHealthItem item = toHealthItem(asset, ledger);
            items.add(item);

            totalPurchase = totalPurchase.add(item.getPurchaseCost());
            totalBook = totalBook.add(item.getCurrentBookValue());
            totalAccDep = totalAccDep.add(item.getAccumulatedDepreciation());
            totalRepairSpend = totalRepairSpend.add(item.getTotalRepairCost());

            if ("EXPIRED".equals(item.getWarrantyAlertState()) || "EXPIRING_SOON".equals(item.getWarrantyAlertState())) {
                warrantyCount++;
                if (!"RETIRED".equals(asset.getStatus()) && asset.getWarrantyExpiry() != null
                        && !asset.getWarrantyExpiry().isAfter(warningCutoff)) {
                    domainEventService.publishEvent(
                            "ASSET_WARRANTY_EXPIRING",
                            "ASSET",
                            asset.getId(),
                            "WARRANTY-" + asset.getId() + "-" + asset.getWarrantyExpiry(),
                            Map.of(
                                    "assetTag", asset.getAssetTag(),
                                    "warrantyExpiry", asset.getWarrantyExpiry().toString(),
                                    "summary", "Warranty alert (" + item.getWarrantyAlertState() + ") for " + asset.getAssetTag() + " (" + asset.getName() + ")",
                                    "link", "/asset-intelligence"
                            )
                    );
                }
            }
            if (item.getReplacementAdvice() != null && !item.getReplacementAdvice().startsWith("Keep in service")) {
                highTcoCount++;
            }
        }

        long pendingExitRecoveries = exitRecoveryRepository.countByRecoveryStatus("PENDING_RETURN");

        return IntelligenceDto.AssetIntelligenceOverview.builder()
                .totalTrackedAssets(assets.size())
                .warrantyExpiringOrExpiredCount(warrantyCount)
                .highTcoAssetsCount(highTcoCount)
                .pendingExitRecoveriesCount(pendingExitRecoveries)
                .totalPurchaseValue(totalPurchase.setScale(2, RoundingMode.HALF_UP))
                .totalCurrentBookValue(totalBook.setScale(2, RoundingMode.HALF_UP))
                .totalAccumulatedDepreciation(totalAccDep.setScale(2, RoundingMode.HALF_UP))
                .totalMaintenanceSpend(totalRepairSpend.setScale(2, RoundingMode.HALF_UP))
                .assets(items)
                .build();
    }

    public AssetDepreciationLedger computeAndSaveLedger(Asset asset, int usefulLifeMonths, BigDecimal salvageInput) {
        BigDecimal purchaseCost = asset.getPurchaseCost() != null ? asset.getPurchaseCost() : BigDecimal.ZERO;
        BigDecimal salvage = salvageInput != null ? salvageInput : BigDecimal.ZERO;
        if (salvage.compareTo(purchaseCost) > 0) {
            salvage = BigDecimal.ZERO;
        }

        BigDecimal depreciableBase = purchaseCost.subtract(salvage).max(BigDecimal.ZERO);
        BigDecimal monthlyDep = depreciableBase.divide(BigDecimal.valueOf(usefulLifeMonths), 2, RoundingMode.HALF_UP);

        long monthsElapsed = 0;
        if (asset.getPurchaseDate() != null) {
            monthsElapsed = Math.max(0, ChronoUnit.MONTHS.between(asset.getPurchaseDate(), LocalDate.now()));
        }
        long cappedMonths = Math.min(monthsElapsed, usefulLifeMonths);

        BigDecimal accumulated = monthlyDep.multiply(BigDecimal.valueOf(cappedMonths))
                .min(depreciableBase)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal bookValue = purchaseCost.subtract(accumulated).max(salvage).setScale(2, RoundingMode.HALF_UP);

        AssetDepreciationLedger ledger = depreciationRepository.findByAssetId(asset.getId())
                .orElse(AssetDepreciationLedger.builder().assetId(asset.getId()).build());
        ledger.setUsefulLifeMonths(usefulLifeMonths);
        ledger.setSalvageValue(salvage.setScale(2, RoundingMode.HALF_UP));
        ledger.setPurchaseCost(purchaseCost.setScale(2, RoundingMode.HALF_UP));
        ledger.setMonthlyDepreciation(monthlyDep);
        ledger.setAccumulatedDepreciation(accumulated);
        ledger.setCurrentBookValue(bookValue);
        ledger.setLastCalculatedAt(LocalDateTime.now());
        return depreciationRepository.save(ledger);
    }

    private IntelligenceDto.AssetHealthItem toHealthItem(Asset asset, AssetDepreciationLedger ledger) {
        List<AssetMaintenance> maint = maintenanceRepository.findByAssetIdOrderByStartedAtDesc(asset.getId());
        BigDecimal repairCost = maint.stream()
                .map(AssetMaintenance::getMaintenanceCost)
                .filter(c -> c != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        String assignedName = null;
        if (asset.getAllocatedEmployeeId() != null) {
            assignedName = employeeRepository.findById(asset.getAllocatedEmployeeId())
                    .map(Employee::getFullName)
                    .orElse(null);
        }

        String warrantyState = resolveWarrantyState(asset.getWarrantyExpiry());
        BigDecimal purchaseCost = ledger.getPurchaseCost();
        BigDecimal tco = purchaseCost.add(repairCost).setScale(2, RoundingMode.HALF_UP);

        String advice = buildReplacementAdvice(asset, purchaseCost, repairCost, maint.size(), ledger.getCurrentBookValue(), warrantyState);

        return IntelligenceDto.AssetHealthItem.builder()
                .assetId(asset.getId())
                .assetTag(asset.getAssetTag())
                .name(asset.getName())
                .category(asset.getCategory() != null ? asset.getCategory().getName() : null)
                .status(asset.getStatus())
                .assignedEmployeeName(assignedName)
                .purchaseDate(asset.getPurchaseDate())
                .warrantyExpiry(asset.getWarrantyExpiry())
                .warrantyAlertState(warrantyState)
                .purchaseCost(purchaseCost)
                .currentBookValue(ledger.getCurrentBookValue())
                .accumulatedDepreciation(ledger.getAccumulatedDepreciation())
                .monthlyDepreciation(ledger.getMonthlyDepreciation())
                .totalRepairCost(repairCost)
                .maintenanceCount(maint.size())
                .totalCostOfOwnership(tco)
                .replacementAdvice(advice)
                .build();
    }

    private String resolveWarrantyState(LocalDate expiry) {
        if (expiry == null) return "UNKNOWN";
        LocalDate today = LocalDate.now();
        if (expiry.isBefore(today)) return "EXPIRED";
        if (!expiry.isAfter(today.plusDays(WARRANTY_WARNING_DAYS))) return "EXPIRING_SOON";
        return "HEALTHY";
    }

    private String buildReplacementAdvice(
            Asset asset, BigDecimal purchaseCost, BigDecimal repairCost, int maintCount,
            BigDecimal bookValue, String warrantyState
    ) {
        if ("DAMAGED".equals(asset.getStatus())) {
            return "Evaluate write-off or immediate hardware replacement (DAMAGED).";
        }
        if (purchaseCost.compareTo(BigDecimal.ZERO) > 0
                && repairCost.divide(purchaseCost, 2, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.30")) > 0) {
            return "High repair TCO (>30% of acquisition cost); recommend refresh cycle.";
        }
        if (maintCount >= 2 || ("EXPIRED".equals(warrantyState) && bookValue.compareTo(new BigDecimal("15000.00")) <= 0)) {
            return "Warranty expired with low remaining book value; schedule planned refresh.";
        }
        return "Keep in service (healthy book value and low maintenance overhead).";
    }
}
