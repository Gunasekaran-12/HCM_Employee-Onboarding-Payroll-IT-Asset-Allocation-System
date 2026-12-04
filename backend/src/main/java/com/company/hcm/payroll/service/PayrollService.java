package com.company.hcm.payroll.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ForbiddenOperationException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.common.util.MaskingUtil;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.intelligence.service.PayrollIntelligenceService;
import com.company.hcm.notifications.service.NotificationService;
import com.company.hcm.payroll.dto.PayrollDto;
import com.company.hcm.payroll.entity.*;
import com.company.hcm.payroll.repository.*;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PayrollService {

    private final PayrollRunRepository runRepository;
    private final PayslipRepository payslipRepository;
    private final SalaryStructureRepository structureRepository;
    private final EmployeeSalaryHistoryRepository salaryHistoryRepository;
    private final PayrollEarningRepository earningRepository;
    private final PayrollDeductionRepository deductionRepository;
    private final EmployeeRepository employeeRepository;
    private final PayrollCalculatorService calculatorService;
    private final PayslipPdfService payslipPdfService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final PayrollIntelligenceService payrollIntelligenceService;

    @Transactional(readOnly = true)
    public List<SalaryStructure> listSalaryStructures() {
        return structureRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional
    public SalaryStructure createSalaryStructure(PayrollDto.CreateSalaryStructureRequest request) {
        String code = request.getCode().trim().toUpperCase();
        if (structureRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new ConflictException("Salary structure code already exists: " + code);
        }

        SalaryStructure structure = SalaryStructure.builder()
                .code(code)
                .name(request.getName().trim())
                .description(request.getDescription())
                .departmentId(request.getDepartmentId())
                .basicPercent(request.getBasicPercent())
                .hraPercent(request.getHraPercent())
                .allowancePercent(request.getAllowancePercent())
                .pfPercent(request.getPfPercent())
                .professionalTax(request.getProfessionalTax())
                .defaultTdsPercent(request.getDefaultTdsPercent())
                .active(true)
                .build();

        SalaryStructure saved = structureRepository.save(structure);
        auditService.record("CREATE_SALARY_STRUCTURE", "SALARY_STRUCTURE", saved.getId(),
                "Created salary structure " + saved.getCode());
        return saved;
    }

    @Transactional
    public EmployeeSalaryHistory configureEmployeeSalary(
            PayrollDto.ConfigureEmployeeSalaryRequest request, UserPrincipal actor
    ) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.getEmployeeId()));

        PayrollDto.SalaryCalculationResult calc = calculatorService.calculateFromComponents(
                request.getBasicSalary(),
                request.getHra(),
                request.getSpecialAllowance(),
                request.getConveyanceAllowance(),
                request.getBonus(),
                request.getPfDeduction(),
                request.getPtDeduction(),
                request.getTdsDeduction(),
                BigDecimal.ZERO
        );

        LocalDate effectiveFrom = request.getEffectiveFrom() != null ? request.getEffectiveFrom() : LocalDate.now();
        BigDecimal prevNet = salaryHistoryRepository.findCurrentSalary(employee.getId())
                .map(h -> calculatorService.calculateFromSalaryHistory(h).getNetSalary())
                .orElse(null);

        // Preserve historical compensation records by closing currently active row
        salaryHistoryRepository.findActiveByEmployeeId(employee.getId()).forEach(prev -> {
            prev.setEffectiveTo(effectiveFrom.minusDays(1));
            salaryHistoryRepository.save(prev);
        });

        EmployeeSalaryHistory record = EmployeeSalaryHistory.builder()
                .employeeId(employee.getId())
                .salaryStructureId(request.getSalaryStructureId())
                .basicSalary(calc.getBasicSalary())
                .hra(calc.getHra())
                .specialAllowance(calc.getSpecialAllowance())
                .conveyanceAllowance(calc.getConveyanceAllowance())
                .bonus(calc.getBonus())
                .grossSalary(calc.getGrossSalary())
                .pfDeduction(calc.getProvidentFund())
                .ptDeduction(calc.getProfessionalTax())
                .tdsDeduction(calc.getIncomeTaxTds())
                .effectiveFrom(effectiveFrom)
                .approvedBy(actor.getEmail())
                .remarks(request.getRemarks())
                .build();

        EmployeeSalaryHistory saved = salaryHistoryRepository.save(record);
        payrollIntelligenceService.detectAndRecordVariance(
                employee, null, effectiveFrom.toString().substring(0, 7),
                prevNet, calc.getNetSalary(), calc.getGrossSalary(), calc.getTotalDeductions(), actor.getEmail()
        );
        auditService.recordWithDiff(
                "CONFIGURE_EMPLOYEE_SALARY", "EMPLOYEE_SALARY", saved.getId(),
                prevNet != null ? "Net INR " + prevNet : "NONE",
                "Gross INR " + calc.getGrossSalary() + " / Net INR " + calc.getNetSalary(),
                request.getRemarks(),
                "Updated salary for " + employee.getEmployeeCode() + " (Gross: INR " + calc.getGrossSalary() + ")"
        );
        return saved;
    }

    @Transactional(readOnly = true)
    public List<EmployeeSalaryHistory> getEmployeeSalaryHistory(String employeeId, UserPrincipal principal) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        boolean isFinanceOrAdmin = principal.hasAnyRole("SUPER_ADMIN", "FINANCE_ADMIN", "FINANCE_MANAGER", "HR_ADMIN");
        boolean isSelf = principal.getId().equals(employee.getUserId()) || principal.getEmail().equalsIgnoreCase(employee.getEmail());
        if (!isFinanceOrAdmin && !isSelf) {
            throw new ForbiddenOperationException("Not authorized to inspect salary history for this employee.");
        }
        return salaryHistoryRepository.findByEmployeeIdOrderByEffectiveFromDescCreatedAtDesc(employeeId);
    }

    @Transactional(readOnly = true)
    public PagedResponse<PayrollRun> listRuns(Pageable pageable) {
        return PagedResponse.from(runRepository.findAllByOrderByPeriodDesc(pageable));
    }

    @Transactional(readOnly = true)
    public PayrollRun getRunById(String id) {
        return runRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found: " + id));
    }

    @Transactional
    public PayrollRun createRun(PayrollDto.CreatePayrollRunRequest request, UserPrincipal actor) {
        String period = request.getPeriod().trim();
        if (runRepository.existsByPeriod(period)) {
            throw new ConflictException("A payroll run already exists for period: " + period);
        }

        PayrollRun run = PayrollRun.builder()
                .period(period)
                .status("DRAFT")
                .notes(request.getNotes())
                .initiatedBy(actor.getEmail())
                .build();

        PayrollRun saved = runRepository.save(run);
        auditService.record("CREATE_PAYROLL_RUN", "PAYROLL", saved.getId(),
                "Created draft payroll run for period " + saved.getPeriod());
        return saved;
    }

    @Transactional
    public PayrollRun processRun(String runId, UserPrincipal actor) {
        PayrollRun run = runRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found: " + runId));

        if ("APPROVED".equals(run.getStatus()) || "PAID".equals(run.getStatus())) {
            throw new ConflictException("Approved or paid payroll runs cannot be silently modified or reprocessed.");
        }

        // Remove existing draft payslips for this run if re-running a DRAFT/PROCESSING batch
        List<Payslip> existingBatch = payslipRepository.findByPayrollRunId(run.getId());
        if (!existingBatch.isEmpty()) {
            payslipRepository.deleteAll(existingBatch);
            payslipRepository.flush();
        }

        List<Employee> eligibleEmployees = employeeRepository.findByStatusIn(List.of("ACTIVE", "APPROVED", "PROBATION"));
        SalaryStructure fallbackStructure = structureRepository.findByCodeIgnoreCase("ENG-BAND")
                .orElseGet(() -> structureRepository.findByActiveTrueOrderByNameAsc().stream().findFirst()
                        .orElseThrow(() -> new BusinessException("No active salary structure configured.")));

        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalDed = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;

        for (Employee emp : eligibleEmployees) {
            if (payslipRepository.existsByEmployeeIdAndPeriod(emp.getId(), run.getPeriod())) {
                throw new ConflictException("Duplicate payroll prevented for employee " + emp.getEmployeeCode() + " in period " + run.getPeriod());
            }

            PayrollDto.SalaryCalculationResult calc = salaryHistoryRepository.findCurrentSalary(emp.getId())
                    .map(calculatorService::calculateFromSalaryHistory)
                    .orElseGet(() -> calculatorService.calculateFromStructure(
                            determineBenchmarkGross(emp.getDesignation().getLevelRank()),
                            structureRepository.findFirstByDepartmentIdAndActiveTrue(emp.getDepartment().getId()).orElse(fallbackStructure)
                    ));

            Payslip payslip = Payslip.builder()
                    .payrollRunId(run.getId())
                    .employeeId(emp.getId())
                    .employeeCode(emp.getEmployeeCode())
                    .employeeName(emp.getFullName())
                    .departmentName(emp.getDepartment().getName())
                    .designationTitle(emp.getDesignation().getTitle())
                    .bankAccountMasked(MaskingUtil.maskAccount(emp.getBankAccountNumber()))
                    .period(run.getPeriod())
                    .basicSalary(calc.getBasicSalary())
                    .hra(calc.getHra())
                    .specialAllowance(calc.getSpecialAllowance())
                    .conveyanceAllowance(calc.getConveyanceAllowance())
                    .bonus(calc.getBonus())
                    .grossSalary(calc.getGrossSalary())
                    .providentFund(calc.getProvidentFund())
                    .professionalTax(calc.getProfessionalTax())
                    .incomeTaxTds(calc.getIncomeTaxTds())
                    .otherDeductions(calc.getOtherDeductions())
                    .totalDeductions(calc.getTotalDeductions())
                    .netSalary(calc.getNetSalary())
                    .paymentStatus("PROCESSED")
                    .build();

            Payslip savedPayslip = payslipRepository.save(payslip);

            List<Payslip> history = payslipRepository.findByEmployeeIdOrderByPeriodDesc(emp.getId(), Pageable.ofSize(5)).getContent();
            BigDecimal prevPeriodNet = history.stream()
                    .filter(p -> !p.getPeriod().equals(run.getPeriod()))
                    .map(Payslip::getNetSalary)
                    .findFirst()
                    .orElse(null);
            payrollIntelligenceService.detectAndRecordVariance(
                    emp, run.getId(), run.getPeriod(), prevPeriodNet,
                    calc.getNetSalary(), calc.getGrossSalary(), calc.getTotalDeductions(), actor.getEmail()
            );

            earningRepository.saveAll(List.of(
                    PayrollEarning.builder().payslipId(savedPayslip.getId()).componentName("Basic Salary").amount(calc.getBasicSalary()).build(),
                    PayrollEarning.builder().payslipId(savedPayslip.getId()).componentName("HRA").amount(calc.getHra()).build(),
                    PayrollEarning.builder().payslipId(savedPayslip.getId()).componentName("Special Allowance").amount(calc.getSpecialAllowance()).build(),
                    PayrollEarning.builder().payslipId(savedPayslip.getId()).componentName("Conveyance").amount(calc.getConveyanceAllowance()).build()
            ));
            deductionRepository.saveAll(List.of(
                    PayrollDeduction.builder().payslipId(savedPayslip.getId()).componentName("Provident Fund").amount(calc.getProvidentFund()).build(),
                    PayrollDeduction.builder().payslipId(savedPayslip.getId()).componentName("Professional Tax").amount(calc.getProfessionalTax()).build(),
                    PayrollDeduction.builder().payslipId(savedPayslip.getId()).componentName("Income Tax (TDS)").amount(calc.getIncomeTaxTds()).build()
            ));

            totalGross = totalGross.add(calc.getGrossSalary());
            totalDed = totalDed.add(calc.getTotalDeductions());
            totalNet = totalNet.add(calc.getNetSalary());
        }

        run.setStatus("PROCESSING");
        run.setTotalEmployees(eligibleEmployees.size());
        run.setTotalGrossPay(totalGross);
        run.setTotalDeductions(totalDed);
        run.setTotalNetPay(totalNet);
        run.setProcessedAt(LocalDateTime.now());

        PayrollRun savedRun = runRepository.save(run);
        auditService.record("PROCESS_PAYROLL_RUN", "PAYROLL", savedRun.getId(),
                "Computed payroll for " + eligibleEmployees.size() + " employees in " + savedRun.getPeriod());
        notificationService.broadcast("Payroll Ready for Approval",
                "Payroll cycle " + savedRun.getPeriod() + " has been computed and awaits finance approval.",
                "ACTION_REQUIRED", "/payroll");

        return savedRun;
    }

    @Transactional
    public PayrollRun approveRun(String runId, PayrollDto.ApprovePayrollRunRequest request, UserPrincipal actor) {
        PayrollRun run = runRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found: " + runId));

        if (!"PROCESSING".equals(run.getStatus())) {
            throw new BusinessException("Only PROCESSING payroll runs can be approved. Current status: " + run.getStatus());
        }

        run.setStatus("APPROVED");
        run.setApprovedBy(actor.getEmail());
        run.setApprovedAt(LocalDateTime.now());
        if (request != null && request.getComments() != null) {
            run.setNotes(request.getComments());
        }

        List<Payslip> payslips = payslipRepository.findByPayrollRunId(run.getId());
        LocalDateTime paidTime = LocalDateTime.now();
        for (Payslip p : payslips) {
            p.setPaymentStatus("PAID");
            p.setPaidOn(paidTime);
        }
        payslipRepository.saveAll(payslips);

        PayrollRun saved = runRepository.save(run);
        auditService.record("APPROVE_PAYROLL_RUN", "PAYROLL", saved.getId(),
                "Approved payroll disbursement for " + saved.getPeriod() + " totaling INR " + saved.getTotalNetPay());
        notificationService.broadcast("Payroll Approved",
                "Payroll for " + saved.getPeriod() + " has been approved by " + actor.getFullName() + ".",
                "SUCCESS", "/payroll");

        return saved;
    }

    @Transactional
    public PayrollRun rejectRun(String runId, PayrollDto.ApprovePayrollRunRequest request, UserPrincipal actor) {
        PayrollRun run = runRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found: " + runId));

        if ("APPROVED".equals(run.getStatus()) || "PAID".equals(run.getStatus())) {
            throw new ConflictException("Approved or paid payroll runs cannot be rejected.");
        }

        run.setStatus("REJECTED");
        run.setApprovedBy(actor.getEmail());
        run.setApprovedAt(LocalDateTime.now());
        if (request != null && request.getComments() != null) {
            run.setNotes(request.getComments());
        }
        PayrollRun saved = runRepository.save(run);
        auditService.record("REJECT_PAYROLL_RUN", "PAYROLL", saved.getId(),
                "Rejected payroll run " + saved.getPeriod());
        return saved;
    }

    @Transactional(readOnly = true)
    public PagedResponse<Payslip> listPayslips(String employeeId, String period, Pageable pageable, UserPrincipal principal) {
        boolean isFinanceOrAdmin = principal.hasAnyRole("SUPER_ADMIN", "FINANCE_ADMIN", "FINANCE_MANAGER");
        String targetEmployeeId = employeeId;

        if (!isFinanceOrAdmin) {
            // Regular employees or non-finance roles can ONLY query their own payslips
            Employee self = employeeRepository.findByUserId(principal.getId())
                    .or(() -> employeeRepository.findByEmailIgnoreCase(principal.getEmail()))
                    .orElse(null);
            if (self == null) {
                return PagedResponse.from(Page.empty(pageable));
            }
            if (employeeId != null && !employeeId.isBlank() && !employeeId.equals(self.getId()) && !employeeId.equals(principal.getId())) {
                throw new ForbiddenOperationException("You are only authorized to view your own payslips.");
            }
            targetEmployeeId = self.getId();
        }

        String p = (period != null && !period.isBlank()) ? period.trim() : null;
        Page<Payslip> page;
        if (targetEmployeeId != null && !targetEmployeeId.isBlank() && p != null) {
            page = payslipRepository.findByEmployeeIdAndPeriodOrderByPeriodDesc(targetEmployeeId, p, pageable);
        } else if (targetEmployeeId != null && !targetEmployeeId.isBlank()) {
            page = payslipRepository.findByEmployeeIdOrderByPeriodDesc(targetEmployeeId, pageable);
        } else if (p != null) {
            page = payslipRepository.findByPeriodOrderByEmployeeNameAsc(p, pageable);
        } else {
            page = payslipRepository.findAllByOrderByPeriodDescEmployeeNameAsc(pageable);
        }

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public Payslip getPayslip(String id, UserPrincipal principal) {
        Payslip payslip = payslipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found: " + id));
        verifyPayslipAccess(payslip, principal);
        return payslip;
    }

    @Transactional(readOnly = true)
    public byte[] downloadPayslipPdf(String id, UserPrincipal principal) {
        Payslip payslip = getPayslip(id, principal);
        return payslipPdfService.generatePayslipPdf(payslip);
    }

    private void verifyPayslipAccess(Payslip payslip, UserPrincipal principal) {
        if (principal.hasAnyRole("SUPER_ADMIN", "FINANCE_ADMIN", "FINANCE_MANAGER")) {
            return;
        }
        Employee owner = employeeRepository.findById(payslip.getEmployeeId()).orElse(null);
        boolean isOwner = owner != null && (principal.getId().equals(owner.getUserId()) || principal.getEmail().equalsIgnoreCase(owner.getEmail()));
        if (!isOwner) {
            throw new ForbiddenOperationException("You are not authorized to access another employee's payslip.");
        }
    }

    private BigDecimal determineBenchmarkGross(int levelRank) {
        if (levelRank >= 8) return new BigDecimal("180000.00");
        if (levelRank >= 6) return new BigDecimal("135000.00");
        return new BigDecimal("90000.00");
    }
}
