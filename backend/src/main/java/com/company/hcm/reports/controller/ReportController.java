package com.company.hcm.reports.controller;

import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.common.util.MaskingUtil;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.payroll.repository.PayslipRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports & Exports", description = "Role-authorized CSV operational exports")
public class ReportController {

    private final EmployeeRepository employeeRepository;
    private final PayslipRepository payslipRepository;
    private final AssetRepository assetRepository;

    @GetMapping("/employees/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Transactional(readOnly = true)
    @Operation(summary = "Export employee directory as CSV")
    public ResponseEntity<byte[]> exportEmployees() {
        StringBuilder sb = new StringBuilder("Employee Code,First Name,Last Name,Email,Department,Designation,Status,Joining Date,Bank Account\n");
        employeeRepository.findWithFilters(null, null, null, null, Pageable.unpaged()).forEach(e ->
                sb.append(csv(e.getEmployeeCode())).append(',')
                  .append(csv(e.getFirstName())).append(',')
                  .append(csv(e.getLastName())).append(',')
                  .append(csv(e.getEmail())).append(',')
                  .append(csv(e.getDepartment().getName())).append(',')
                  .append(csv(e.getDesignation().getTitle())).append(',')
                  .append(csv(e.getStatus())).append(',')
                  .append(csv(String.valueOf(e.getJoiningDate()))).append(',')
                  .append(csv(MaskingUtil.maskAccount(e.getBankAccountNumber()))).append('\n')
        );
        return csvResponse("employees_directory_report.csv", sb.toString());
    }

    @GetMapping("/payroll/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Transactional(readOnly = true)
    @Operation(summary = "Export payroll records as CSV")
    public ResponseEntity<byte[]> exportPayroll(@RequestParam(required = false) String period) {
        StringBuilder sb = new StringBuilder("Period,Employee Code,Employee Name,Department,Gross Salary,Total Deductions,Net Salary,Status\n");
        var page = (period != null && !period.isBlank())
                ? payslipRepository.findByPeriodOrderByEmployeeNameAsc(period.trim(), Pageable.unpaged())
                : payslipRepository.findAllByOrderByPeriodDescEmployeeNameAsc(Pageable.unpaged());
        page.forEach(p ->
                sb.append(csv(p.getPeriod())).append(',')
                  .append(csv(p.getEmployeeCode())).append(',')
                  .append(csv(p.getEmployeeName())).append(',')
                  .append(csv(p.getDepartmentName())).append(',')
                  .append(p.getGrossSalary()).append(',')
                  .append(p.getTotalDeductions()).append(',')
                  .append(p.getNetSalary()).append(',')
                  .append(csv(p.getPaymentStatus())).append('\n')
        );
        return csvResponse("payroll_ledger_report.csv", sb.toString());
    }

    @GetMapping("/assets/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Transactional(readOnly = true)
    @Operation(summary = "Export IT asset inventory as CSV")
    public ResponseEntity<byte[]> exportAssets() {
        StringBuilder sb = new StringBuilder("Asset Tag,Serial Number,Name,Category,Model,Status,Condition,Location\n");
        assetRepository.findWithFilters(null, null, null, Pageable.unpaged()).forEach(a ->
                sb.append(csv(a.getAssetTag())).append(',')
                  .append(csv(a.getSerialNumber())).append(',')
                  .append(csv(a.getName())).append(',')
                  .append(csv(a.getCategory().getName())).append(',')
                  .append(csv(a.getModel())).append(',')
                  .append(csv(a.getStatus())).append(',')
                  .append(csv(a.getCondition())).append(',')
                  .append(csv(a.getLocation())).append('\n')
        );
        return csvResponse("it_assets_inventory_report.csv", sb.toString());
    }

    private ResponseEntity<byte[]> csvResponse(String filename, String content) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(content.getBytes(StandardCharsets.UTF_8));
    }

    private String csv(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
