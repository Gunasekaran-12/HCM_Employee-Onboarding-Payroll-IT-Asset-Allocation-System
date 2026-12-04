package com.company.hcm.dashboard.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardDto {
    private long totalEmployees;
    private long activeEmployees;
    private long probationEmployees;
    private long onLeaveEmployees;
    private long pendingOnboardingCount;
    private long completedOnboardingCount;
    private long pendingApprovalsCount;
    private long pendingPayrollApprovalsCount;
    private BigDecimal currentMonthPayrollTotal;
    private long totalAssetsCount;
    private long availableAssetsCount;
    private long allocatedAssetsCount;

    private List<DepartmentMetric> departmentBreakdown;
    private List<PayrollTrendMetric> monthlyPayrollTrends;
    private List<AssetDistributionMetric> assetDistribution;
    private List<RecentActivityMetric> recentActivity;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DepartmentMetric {
        private String department;
        private long count;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PayrollTrendMetric {
        private String month;
        private BigDecimal grossPay;
        private BigDecimal netPay;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssetDistributionMetric {
        private String status;
        private long count;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecentActivityMetric {
        private String id;
        private String title;
        private String category;
        private String timestamp;
        private String user;
    }
}
