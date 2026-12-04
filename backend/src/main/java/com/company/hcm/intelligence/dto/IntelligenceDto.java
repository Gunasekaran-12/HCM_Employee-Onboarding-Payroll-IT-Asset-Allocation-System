package com.company.hcm.intelligence.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class IntelligenceDto {

    private IntelligenceDto() {}

    // ---------------- Payroll Intelligence ----------------

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SimulatePayrollRequest {
        @NotBlank(message = "Employee ID is required")
        private String employeeId;

        private String basePeriod;

        @NotNull @DecimalMin("0.00")
        private BigDecimal proposedBasic;

        @NotNull @DecimalMin("0.00")
        private BigDecimal proposedHra;

        @NotNull @DecimalMin("0.00")
        private BigDecimal proposedAllowances;

        @DecimalMin("0.00")
        private BigDecimal proposedBonus = BigDecimal.ZERO;

        @NotNull @DecimalMin("0.00")
        private BigDecimal proposedPf;

        @NotNull @DecimalMin("0.00")
        private BigDecimal proposedPt;

        @NotNull @DecimalMin("0.00")
        private BigDecimal proposedTds;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class VarianceAlertDto {
        private String id;
        private String employeeId;
        private String employeeCode;
        private String employeeName;
        private String department;
        private String payrollRunId;
        private String period;
        private String alertType;
        private String severity;
        private BigDecimal previousAmount;
        private BigDecimal newAmount;
        private BigDecimal variancePercent;
        private String explanation;
        private String modifiedBy;
        private String approvalStatus;
        private boolean acknowledged;
        private String acknowledgedBy;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PayrollSimulationResponse {
        private String id;
        private String employeeId;
        private String employeeCode;
        private String employeeName;
        private String basePeriod;
        private BigDecimal currentGross;
        private BigDecimal simulatedGross;
        private BigDecimal currentNet;
        private BigDecimal simulatedNet;
        private BigDecimal deltaNet;
        private BigDecimal variancePercent;
        private String explanation;
        private boolean requiresFinanceReview;
        private String simulatedBy;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PayrollIntelligenceOverview {
        private long unacknowledgedAlerts;
        private long criticalAlerts;
        private long simulationsRun;
        private List<VarianceAlertDto> alerts;
        private List<PayrollSimulationResponse> recentSimulations;
    }

    // ---------------- Asset Lifecycle Intelligence ----------------

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateDepreciationPolicyRequest {
        private int usefulLifeMonths = 36;
        private BigDecimal salvageValue = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssetHealthItem {
        private String assetId;
        private String assetTag;
        private String name;
        private String category;
        private String status;
        private String assignedEmployeeName;
        private LocalDate purchaseDate;
        private LocalDate warrantyExpiry;
        private String warrantyAlertState; // HEALTHY, EXPIRING_SOON, EXPIRED, UNKNOWN
        private BigDecimal purchaseCost;
        private BigDecimal currentBookValue;
        private BigDecimal accumulatedDepreciation;
        private BigDecimal monthlyDepreciation;
        private BigDecimal totalRepairCost;
        private long maintenanceCount;
        private BigDecimal totalCostOfOwnership;
        private String replacementAdvice;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssetIntelligenceOverview {
        private long totalTrackedAssets;
        private long warrantyExpiringOrExpiredCount;
        private long highTcoAssetsCount;
        private long pendingExitRecoveriesCount;
        private BigDecimal totalPurchaseValue;
        private BigDecimal totalCurrentBookValue;
        private BigDecimal totalAccumulatedDepreciation;
        private BigDecimal totalMaintenanceSpend;
        private List<AssetHealthItem> assets;
    }

    // ---------------- Workforce Skills Intelligence ----------------

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpsertEmployeeSkillRequest {
        @NotBlank(message = "Employee ID is required")
        private String employeeId;

        @NotBlank(message = "Skill ID is required")
        private String skillId;

        @NotBlank(message = "Proficiency level is required")
        private String proficiencyLevel;

        @NotNull @DecimalMin("0.0")
        private BigDecimal yearsExperience;

        private boolean targetInterest;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddCertificationRequest {
        @NotBlank(message = "Employee ID is required")
        private String employeeId;

        @NotBlank(message = "Certification title is required")
        private String title;

        @NotBlank(message = "Issuing organization is required")
        private String issuingOrg;

        private String credentialId;

        @NotNull(message = "Issued date is required")
        private LocalDate issuedDate;

        private LocalDate expiryDate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EmployeeSkillItem {
        private String id;
        private String skillId;
        private String skillCode;
        private String skillName;
        private String category;
        private String proficiencyLevel;
        private BigDecimal yearsExperience;
        private boolean targetInterest;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DepartmentSkillSummary {
        private String department;
        private long employeeCount;
        private long skillAssignments;
        private List<String> topSkills;
        private List<String> skillGaps;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OpportunityMatchRecommendation {
        private String opportunityId;
        private String title;
        private String targetRole;
        private String departmentName;
        private int matchScorePercent;
        private List<String> matchedSkills;
        private List<String> missingOrGapSkills;
        private String learningPathSummary;
        private String explanation;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WorkforceSkillsOverview {
        private long catalogCount;
        private long totalSkillAssignments;
        private long totalCertifications;
        private List<DepartmentSkillSummary> departmentMatrix;
        private List<OpportunityMatchRecommendation> sampleRecommendations;
    }
}
