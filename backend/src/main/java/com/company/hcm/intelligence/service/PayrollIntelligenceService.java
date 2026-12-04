package com.company.hcm.intelligence.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.integration.service.DomainEventService;
import com.company.hcm.intelligence.dto.IntelligenceDto;
import com.company.hcm.intelligence.entity.PayrollSimulation;
import com.company.hcm.intelligence.entity.PayrollVarianceAlert;
import com.company.hcm.intelligence.repository.PayrollSimulationRepository;
import com.company.hcm.intelligence.repository.PayrollVarianceAlertRepository;
import com.company.hcm.payroll.dto.PayrollDto;
import com.company.hcm.payroll.entity.EmployeeSalaryHistory;
import com.company.hcm.payroll.repository.EmployeeSalaryHistoryRepository;
import com.company.hcm.payroll.service.PayrollCalculatorService;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PayrollIntelligenceService {

    private static final BigDecimal VARIANCE_THRESHOLD_PCT = new BigDecimal("15.00");
    private static final BigDecimal CRITICAL_VARIANCE_PCT = new BigDecimal("30.00");
    private static final BigDecimal DEDUCTION_RATIO_THRESHOLD = new BigDecimal("0.40");

    private final PayrollVarianceAlertRepository alertRepository;
    private final PayrollSimulationRepository simulationRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeSalaryHistoryRepository salaryHistoryRepository;
    private final PayrollCalculatorService calculatorService;
    private final AuditService auditService;
    private final DomainEventService domainEventService;

    @Transactional
    public IntelligenceDto.PayrollSimulationResponse simulatePayroll(
            IntelligenceDto.SimulatePayrollRequest request,
            UserPrincipal actor
    ) {
        Employee emp = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.getEmployeeId()));

        PayrollDto.SalaryCalculationResult simulated = calculatorService.calculateFromComponents(
                request.getProposedBasic(),
                request.getProposedHra(),
                request.getProposedAllowances(),
                BigDecimal.ZERO,
                request.getProposedBonus() != null ? request.getProposedBonus() : BigDecimal.ZERO,
                request.getProposedPf(),
                request.getProposedPt(),
                request.getProposedTds(),
                BigDecimal.ZERO
        );

        PayrollDto.SalaryCalculationResult current = salaryHistoryRepository.findCurrentSalary(emp.getId())
                .map(calculatorService::calculateFromSalaryHistory)
                .orElse(simulated);

        BigDecimal currentNet = current.getNetSalary();
        BigDecimal simulatedNet = simulated.getNetSalary();
        BigDecimal deltaNet = simulatedNet.subtract(currentNet).setScale(2, RoundingMode.HALF_UP);
        BigDecimal variancePct = computePercentVariance(currentNet, simulatedNet);

        boolean highVariance = variancePct.abs().compareTo(VARIANCE_THRESHOLD_PCT) >= 0;
        boolean heavyDeductions = simulated.getGrossSalary().compareTo(BigDecimal.ZERO) > 0
                && simulated.getTotalDeductions().divide(simulated.getGrossSalary(), 4, RoundingMode.HALF_UP)
                        .compareTo(DEDUCTION_RATIO_THRESHOLD) > 0;

        StringBuilder explanation = new StringBuilder();
        explanation.append("Simulation compares current net pay (INR ").append(currentNet)
                .append(") vs proposed net pay (INR ").append(simulatedNet)
                .append(", variance ").append(variancePct).append("%). ");
        if (highVariance) {
            explanation.append("Exceeds +/-15% variance threshold; manual Finance Director review recommended before payroll commit. ");
        }
        if (heavyDeductions) {
            explanation.append("Total statutory/tax deductions exceed 40% of gross compensation.");
        }
        if (!highVariance && !heavyDeductions) {
            explanation.append("Compensation adjustment lies within standard (+/-15%) variance tolerance.");
        }

        PayrollSimulation sim = PayrollSimulation.builder()
                .employeeId(emp.getId())
                .basePeriod(request.getBasePeriod())
                .proposedBasic(simulated.getBasicSalary())
                .proposedHra(simulated.getHra())
                .proposedAllowances(simulated.getSpecialAllowance())
                .proposedBonus(simulated.getBonus())
                .proposedPf(simulated.getProvidentFund())
                .proposedPt(simulated.getProfessionalTax())
                .proposedTds(simulated.getIncomeTaxTds())
                .currentGross(current.getGrossSalary())
                .simulatedGross(simulated.getGrossSalary())
                .currentNet(currentNet)
                .simulatedNet(simulatedNet)
                .deltaNet(deltaNet)
                .variancePercent(variancePct)
                .explanation(explanation.toString().trim())
                .simulatedBy(actor.getEmail())
                .build();

        PayrollSimulation saved = simulationRepository.save(sim);
        auditService.record("RUN_PAYROLL_SIMULATION", "PAYROLL_SIMULATION", saved.getId(),
                "Simulated compensation for " + emp.getEmployeeCode() + ": Net delta INR " + deltaNet + " (" + variancePct + "%)");

        return toSimulationResponse(saved, emp, highVariance || heavyDeductions);
    }

    @Transactional
    public void detectAndRecordVariance(
            Employee emp,
            String payrollRunId,
            String period,
            BigDecimal prevNet,
            BigDecimal newNet,
            BigDecimal grossSalary,
            BigDecimal totalDeductions,
            String actorEmail
    ) {
        if (prevNet != null && prevNet.compareTo(BigDecimal.ZERO) > 0 && newNet != null) {
            BigDecimal variancePct = computePercentVariance(prevNet, newNet);
            if (variancePct.abs().compareTo(VARIANCE_THRESHOLD_PCT) >= 0) {
                boolean isSpike = variancePct.compareTo(BigDecimal.ZERO) > 0;
                String severity = variancePct.abs().compareTo(CRITICAL_VARIANCE_PCT) >= 0 ? "CRITICAL" : "WARNING";
                String explanation = String.format(
                        "Net pay changed by %s%% (from INR %s to INR %s) for %s in period %s. Flagged for Finance approval; no automatic disbursement.",
                        variancePct, prevNet, newNet, emp.getEmployeeCode(), period
                );

                PayrollVarianceAlert alert = alertRepository.save(PayrollVarianceAlert.builder()
                        .employeeId(emp.getId())
                        .payrollRunId(payrollRunId)
                        .period(period)
                        .alertType(isSpike ? "SALARY_SPIKE" : "NET_VARIANCE")
                        .severity(severity)
                        .previousAmount(prevNet)
                        .newAmount(newNet)
                        .variancePercent(variancePct)
                        .explanation(explanation)
                        .modifiedBy(actorEmail)
                        .approvalStatus("PENDING_FINANCE_REVIEW")
                        .acknowledged(false)
                        .build());

                domainEventService.publishEvent(
                        "PAYROLL_VARIANCE_DETECTED",
                        "PAYROLL_VARIANCE_ALERT",
                        alert.getId(),
                        "PVAR-" + emp.getId() + "-" + period + "-" + alert.getAlertType(),
                        Map.of(
                                "employeeCode", emp.getEmployeeCode(),
                                "variancePercent", variancePct,
                                "severity", severity,
                                "summary", explanation,
                                "link", "/payroll-intelligence"
                        )
                );
            }
        }

        if (grossSalary != null && grossSalary.compareTo(BigDecimal.ZERO) > 0 && totalDeductions != null) {
            BigDecimal ratio = totalDeductions.divide(grossSalary, 4, RoundingMode.HALF_UP);
            if (ratio.compareTo(DEDUCTION_RATIO_THRESHOLD) > 0) {
                BigDecimal dedPct = ratio.multiply(new BigDecimal("100.00")).setScale(2, RoundingMode.HALF_UP);
                String explanation = "Deductions total INR " + totalDeductions + " (" + dedPct
                        + "% of gross INR " + grossSalary + "), exceeding the 40% compliance guardrail.";

                alertRepository.save(PayrollVarianceAlert.builder()
                        .employeeId(emp.getId())
                        .payrollRunId(payrollRunId)
                        .period(period)
                        .alertType("UNUSUAL_DEDUCTION")
                        .severity("WARNING")
                        .previousAmount(grossSalary)
                        .newAmount(totalDeductions)
                        .variancePercent(dedPct)
                        .explanation(explanation)
                        .modifiedBy(actorEmail)
                        .approvalStatus("PENDING_FINANCE_REVIEW")
                        .acknowledged(false)
                        .build());
            }
        }
    }

    @Transactional
    public IntelligenceDto.VarianceAlertDto acknowledgeAlert(String alertId, UserPrincipal actor) {
        PayrollVarianceAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Variance alert not found: " + alertId));

        alert.setAcknowledged(true);
        alert.setAcknowledgedBy(actor.getEmail());
        alert.setApprovalStatus("ACKNOWLEDGED");
        PayrollVarianceAlert saved = alertRepository.save(alert);

        auditService.recordWithDiff(
                "ACKNOWLEDGE_PAYROLL_VARIANCE", "PAYROLL_VARIANCE_ALERT", saved.getId(),
                "PENDING_FINANCE_REVIEW", "ACKNOWLEDGED", saved.getExplanation(),
                "Finance reviewed and acknowledged variance alert for period " + saved.getPeriod()
        );
        return toAlertDto(saved);
    }

    @Transactional(readOnly = true)
    public IntelligenceDto.PayrollIntelligenceOverview getOverview() {
        List<PayrollVarianceAlert> alerts = alertRepository.findAllByOrderByCreatedAtDesc();
        List<PayrollSimulation> sims = simulationRepository.findAllByOrderByCreatedAtDesc();

        long unack = alerts.stream().filter(a -> !a.isAcknowledged()).count();
        long critical = alerts.stream().filter(a -> "CRITICAL".equals(a.getSeverity()) && !a.isAcknowledged()).count();

        return IntelligenceDto.PayrollIntelligenceOverview.builder()
                .unacknowledgedAlerts(unack)
                .criticalAlerts(critical)
                .simulationsRun(sims.size())
                .alerts(alerts.stream().map(this::toAlertDto).toList())
                .recentSimulations(sims.stream().limit(20).map(s -> {
                    Employee emp = employeeRepository.findById(s.getEmployeeId()).orElse(null);
                    boolean needsReview = s.getVariancePercent().abs().compareTo(VARIANCE_THRESHOLD_PCT) >= 0;
                    return toSimulationResponse(s, emp, needsReview);
                }).toList())
                .build();
    }

    private BigDecimal computePercentVariance(BigDecimal base, BigDecimal proposed) {
        if (base == null || base.compareTo(BigDecimal.ZERO) == 0) {
            return proposed != null && proposed.compareTo(BigDecimal.ZERO) > 0
                    ? new BigDecimal("100.00")
                    : BigDecimal.ZERO;
        }
        return proposed.subtract(base)
                .multiply(new BigDecimal("100.00"))
                .divide(base, 2, RoundingMode.HALF_UP);
    }

    private IntelligenceDto.VarianceAlertDto toAlertDto(PayrollVarianceAlert a) {
        Employee emp = employeeRepository.findById(a.getEmployeeId()).orElse(null);
        return IntelligenceDto.VarianceAlertDto.builder()
                .id(a.getId())
                .employeeId(a.getEmployeeId())
                .employeeCode(emp != null ? emp.getEmployeeCode() : a.getEmployeeId())
                .employeeName(emp != null ? emp.getFullName() : "Employee")
                .department(emp != null && emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .payrollRunId(a.getPayrollRunId())
                .period(a.getPeriod())
                .alertType(a.getAlertType())
                .severity(a.getSeverity())
                .previousAmount(a.getPreviousAmount())
                .newAmount(a.getNewAmount())
                .variancePercent(a.getVariancePercent())
                .explanation(a.getExplanation())
                .modifiedBy(a.getModifiedBy())
                .approvalStatus(a.getApprovalStatus())
                .acknowledged(a.isAcknowledged())
                .acknowledgedBy(a.getAcknowledgedBy())
                .createdAt(a.getCreatedAt())
                .build();
    }

    private IntelligenceDto.PayrollSimulationResponse toSimulationResponse(
            PayrollSimulation s, Employee emp, boolean requiresReview
    ) {
        return IntelligenceDto.PayrollSimulationResponse.builder()
                .id(s.getId())
                .employeeId(s.getEmployeeId())
                .employeeCode(emp != null ? emp.getEmployeeCode() : s.getEmployeeId())
                .employeeName(emp != null ? emp.getFullName() : "Employee")
                .basePeriod(s.getBasePeriod())
                .currentGross(s.getCurrentGross())
                .simulatedGross(s.getSimulatedGross())
                .currentNet(s.getCurrentNet())
                .simulatedNet(s.getSimulatedNet())
                .deltaNet(s.getDeltaNet())
                .variancePercent(s.getVariancePercent())
                .explanation(s.getExplanation())
                .requiresFinanceReview(requiresReview)
                .simulatedBy(s.getSimulatedBy())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
