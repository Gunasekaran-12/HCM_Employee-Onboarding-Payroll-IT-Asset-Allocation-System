package com.company.hcm.dashboard.service;

import com.company.hcm.approvals.repository.ApprovalRequestRepository;
import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.audit.entity.AuditLog;
import com.company.hcm.audit.repository.AuditLogRepository;
import com.company.hcm.dashboard.dto.DashboardDto;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.onboarding.repository.OnboardingRecordRepository;
import com.company.hcm.payroll.entity.PayrollRun;
import com.company.hcm.payroll.entity.Payslip;
import com.company.hcm.payroll.repository.PayrollRunRepository;
import com.company.hcm.payroll.repository.PayslipRepository;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final EmployeeRepository employeeRepository;
    private final OnboardingRecordRepository onboardingRepository;
    private final ApprovalRequestRepository approvalRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final PayslipRepository payslipRepository;
    private final AssetRepository assetRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public DashboardDto getOrganizationStats() {
        long totalEmployees = employeeRepository.count();
        long activeEmployees = employeeRepository.countByStatus("ACTIVE");
        long probationEmployees = employeeRepository.countByStatus("PROBATION") + employeeRepository.countByStatus("APPROVED");
        long onLeaveEmployees = employeeRepository.countByStatus("ON_LEAVE");
        long pendingOnboarding = onboardingRepository.countByStatus("IN_PROGRESS")
                + onboardingRepository.countByStatus("NOT_STARTED")
                + onboardingRepository.countByStatus("PENDING_APPROVAL");
        long completedOnboarding = onboardingRepository.countByStatus("COMPLETED");
        long pendingApprovals = approvalRepository.countByStatus("PENDING");
        long pendingPayrollApprovals = approvalRepository.countByRequestTypeAndStatus("PAYROLL", "PENDING");
        long totalAssets = assetRepository.count();
        long availableAssets = assetRepository.countByStatus("AVAILABLE");
        long allocatedAssets = assetRepository.countByStatus("ALLOCATED");

        List<PayrollRun> runs = payrollRunRepository.findAllByOrderByPeriodAsc();
        BigDecimal latestPayroll = runs.isEmpty()
                ? BigDecimal.ZERO
                : runs.get(runs.size() - 1).getTotalNetPay();

        List<DashboardDto.DepartmentMetric> deptMetrics = employeeRepository.countByDepartmentGrouped().stream()
                .map(row -> DashboardDto.DepartmentMetric.builder()
                        .department((String) row[0])
                        .count(((Number) row[1]).longValue())
                        .build())
                .toList();

        List<DashboardDto.PayrollTrendMetric> payrollTrends = runs.stream()
                .map(run -> DashboardDto.PayrollTrendMetric.builder()
                        .month(run.getPeriod())
                        .grossPay(run.getTotalGrossPay())
                        .netPay(run.getTotalNetPay())
                        .build())
                .toList();

        List<DashboardDto.AssetDistributionMetric> assetDistribution = assetRepository.countGroupedByStatus().stream()
                .map(row -> DashboardDto.AssetDistributionMetric.builder()
                        .status((String) row[0])
                        .count(((Number) row[1]).longValue())
                        .build())
                .toList();

        List<AuditLog> auditLogs = auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 6)).getContent();
        List<DashboardDto.RecentActivityMetric> recentActivity = auditLogs.stream()
                .map(log -> DashboardDto.RecentActivityMetric.builder()
                        .id(log.getId())
                        .title(log.getAction())
                        .category(log.getEntityType())
                        .timestamp(log.getCreatedAt() != null ? log.getCreatedAt().toString() : "")
                        .user(log.getActorName())
                        .build())
                .toList();

        return DashboardDto.builder()
                .totalEmployees(totalEmployees)
                .activeEmployees(activeEmployees)
                .probationEmployees(probationEmployees)
                .onLeaveEmployees(onLeaveEmployees)
                .pendingOnboardingCount(pendingOnboarding)
                .completedOnboardingCount(completedOnboarding)
                .pendingApprovalsCount(pendingApprovals)
                .pendingPayrollApprovalsCount(pendingPayrollApprovals)
                .currentMonthPayrollTotal(latestPayroll)
                .totalAssetsCount(totalAssets)
                .availableAssetsCount(availableAssets)
                .allocatedAssetsCount(allocatedAssets)
                .departmentBreakdown(deptMetrics)
                .monthlyPayrollTrends(payrollTrends)
                .assetDistribution(assetDistribution)
                .recentActivity(recentActivity)
                .build();
    }

    @Transactional(readOnly = true)
    public DashboardDto getEmployeeSelfStats(UserPrincipal principal) {
        Employee self = employeeRepository.findByUserId(principal.getId())
                .or(() -> employeeRepository.findByEmailIgnoreCase(principal.getEmail()))
                .orElse(null);

        if (self == null) {
            return DashboardDto.builder()
                    .currentMonthPayrollTotal(BigDecimal.ZERO)
                    .departmentBreakdown(List.of())
                    .monthlyPayrollTrends(List.of())
                    .assetDistribution(List.of())
                    .recentActivity(List.of())
                    .build();
        }

        List<Payslip> myPayslips = payslipRepository.findByEmployeeIdOrderByPeriodDesc(self.getId(), PageRequest.of(0, 6)).getContent();
        BigDecimal latestNet = myPayslips.isEmpty() ? BigDecimal.ZERO : myPayslips.get(0).getNetSalary();
        long assignedAssets = assetRepository.findByAllocatedEmployeeId(self.getId()).size();

        List<DashboardDto.PayrollTrendMetric> personalTrends = myPayslips.stream()
                .map(p -> DashboardDto.PayrollTrendMetric.builder()
                        .month(p.getPeriod())
                        .grossPay(p.getGrossSalary())
                        .netPay(p.getNetSalary())
                        .build())
                .toList();

        return DashboardDto.builder()
                .totalEmployees(1)
                .activeEmployees("ACTIVE".equals(self.getStatus()) ? 1 : 0)
                .currentMonthPayrollTotal(latestNet)
                .allocatedAssetsCount(assignedAssets)
                .totalAssetsCount(assignedAssets)
                .departmentBreakdown(List.of(new DashboardDto.DepartmentMetric(self.getDepartment().getName(), 1)))
                .monthlyPayrollTrends(personalTrends)
                .assetDistribution(List.of(new DashboardDto.AssetDistributionMetric("ALLOCATED", assignedAssets)))
                .recentActivity(List.of())
                .build();
    }
}
