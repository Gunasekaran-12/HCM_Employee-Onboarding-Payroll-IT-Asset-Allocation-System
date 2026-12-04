package com.company.hcm.payroll.controller;

import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.payroll.dto.PayrollDto;
import com.company.hcm.payroll.entity.EmployeeSalaryHistory;
import com.company.hcm.payroll.entity.PayrollRun;
import com.company.hcm.payroll.entity.Payslip;
import com.company.hcm.payroll.entity.SalaryStructure;
import com.company.hcm.payroll.service.PayrollService;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payroll")
@RequiredArgsConstructor
@Tag(name = "Payroll Management", description = "Salary structures, BigDecimal payroll processing, approvals, and OpenPDF payslips")
public class PayrollController {

    private final PayrollService payrollService;

    @GetMapping("/structures")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'HR_ADMIN')")
    @Operation(summary = "List active salary structures")
    public ResponseEntity<ApiResponse<List<SalaryStructure>>> getStructures() {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.listSalaryStructures()));
    }

    @PostMapping("/structures")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN')")
    @Operation(summary = "Create a configurable salary structure")
    public ResponseEntity<ApiResponse<SalaryStructure>> createStructure(
            @Valid @RequestBody PayrollDto.CreateSalaryStructureRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Salary structure created.", payrollService.createSalaryStructure(request)));
    }

    @PostMapping("/salaries")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN')")
    @Operation(summary = "Configure employee compensation while preserving salary history")
    public ResponseEntity<ApiResponse<EmployeeSalaryHistory>> configureSalary(
            @Valid @RequestBody PayrollDto.ConfigureEmployeeSalaryRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Employee salary configured.", payrollService.configureEmployeeSalary(request, principal)));
    }

    @GetMapping("/salaries/{employeeId}/history")
    @Operation(summary = "View compensation history for an employee")
    public ResponseEntity<ApiResponse<List<EmployeeSalaryHistory>>> salaryHistory(
            @PathVariable String employeeId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getEmployeeSalaryHistory(employeeId, principal)));
    }

    @GetMapping("/runs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "List payroll runs")
    public ResponseEntity<ApiResponse<PagedResponse<PayrollRun>>> getRuns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.listRuns(PageRequest.of(page, size))));
    }

    @GetMapping("/runs/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Get payroll run details")
    public ResponseEntity<ApiResponse<PayrollRun>> getRun(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getRunById(id)));
    }

    @PostMapping("/runs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN')")
    @Operation(summary = "Create a draft payroll run for YYYY-MM")
    public ResponseEntity<ApiResponse<PayrollRun>> createRun(
            @Valid @RequestBody PayrollDto.CreatePayrollRunRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payroll cycle initialized.", payrollService.createRun(request, principal)));
    }

    @PostMapping("/runs/{id}/process")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN')")
    @Operation(summary = "Calculate earnings, deductions, and net pay for a payroll run")
    public ResponseEntity<ApiResponse<PayrollRun>> processRun(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Payroll calculations completed.", payrollService.processRun(id, principal)));
    }

    @PostMapping("/runs/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Approve processed payroll run and release payslips")
    public ResponseEntity<ApiResponse<PayrollRun>> approveRun(
            @PathVariable String id,
            @RequestBody(required = false) PayrollDto.ApprovePayrollRunRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Payroll approved for disbursement.",
                payrollService.approveRun(id, request, principal)));
    }

    @PostMapping("/runs/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Reject a draft/processing payroll run")
    public ResponseEntity<ApiResponse<PayrollRun>> rejectRun(
            @PathVariable String id,
            @RequestBody(required = false) PayrollDto.ApprovePayrollRunRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Payroll run rejected.",
                payrollService.rejectRun(id, request, principal)));
    }

    @GetMapping("/payslips")
    @Operation(summary = "List payslips (Finance/Admin see all; Employees see only their own)")
    public ResponseEntity<ApiResponse<PagedResponse<Payslip>>> getPayslips(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String period,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.listPayslips(
                employeeId, period, PageRequest.of(page, size), principal)));
    }

    @GetMapping("/records")
    @Operation(summary = "Alias endpoint for listing payslip records")
    public ResponseEntity<ApiResponse<PagedResponse<Payslip>>> getRecords(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String period,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return getPayslips(employeeId, period, page, size, principal);
    }

    @GetMapping("/payslips/{id}")
    @Operation(summary = "View single payslip (Finance/Admin or owning Employee)")
    public ResponseEntity<ApiResponse<Payslip>> getPayslip(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getPayslip(id, principal)));
    }

    @GetMapping("/payslips/{id}/download")
    @Operation(summary = "Download PDF payslip statement")
    public ResponseEntity<byte[]> downloadPayslip(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Payslip payslip = payrollService.getPayslip(id, principal);
        byte[] pdfBytes = payrollService.downloadPayslipPdf(id, principal);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"Payslip_" + payslip.getEmployeeCode() + "_" + payslip.getPeriod() + ".pdf\"")
                .body(pdfBytes);
    }
}
