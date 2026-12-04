package com.company.hcm.payroll.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PayrollDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreatePayrollRunRequest {
        @NotBlank(message = "Payroll period (YYYY-MM) is required")
        @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Period must match YYYY-MM format")
        private String period;

        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApprovePayrollRunRequest {
        private String comments;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateSalaryStructureRequest {
        @NotBlank(message = "Structure code is required")
        private String code;

        @NotBlank(message = "Structure name is required")
        private String name;

        private String description;
        private String departmentId;

        @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
        private BigDecimal basicPercent;

        @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
        private BigDecimal hraPercent;

        @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
        private BigDecimal allowancePercent;

        @NotNull @DecimalMin("0.00") @DecimalMax("50.00")
        private BigDecimal pfPercent;

        @NotNull @DecimalMin("0.00")
        private BigDecimal professionalTax;

        @NotNull @DecimalMin("0.00") @DecimalMax("50.00")
        private BigDecimal defaultTdsPercent;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConfigureEmployeeSalaryRequest {
        @NotBlank(message = "Employee ID is required")
        private String employeeId;

        private String salaryStructureId;

        @NotNull(message = "Basic salary is required")
        @DecimalMin(value = "0.00", message = "Basic salary cannot be negative")
        private BigDecimal basicSalary;

        @NotNull(message = "HRA is required")
        @DecimalMin(value = "0.00", message = "HRA cannot be negative")
        private BigDecimal hra;

        @NotNull(message = "Special allowance is required")
        @DecimalMin(value = "0.00", message = "Special allowance cannot be negative")
        private BigDecimal specialAllowance;

        @DecimalMin(value = "0.00", message = "Conveyance allowance cannot be negative")
        private BigDecimal conveyanceAllowance;

        @DecimalMin(value = "0.00", message = "Bonus cannot be negative")
        private BigDecimal bonus;

        @DecimalMin(value = "0.00", message = "PF deduction cannot be negative")
        private BigDecimal pfDeduction;

        @DecimalMin(value = "0.00", message = "PT deduction cannot be negative")
        private BigDecimal ptDeduction;

        @DecimalMin(value = "0.00", message = "TDS deduction cannot be negative")
        private BigDecimal tdsDeduction;

        private LocalDate effectiveFrom;
        private String remarks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SalaryCalculationResult {
        private BigDecimal basicSalary;
        private BigDecimal hra;
        private BigDecimal specialAllowance;
        private BigDecimal conveyanceAllowance;
        private BigDecimal bonus;
        private BigDecimal grossSalary;
        private BigDecimal providentFund;
        private BigDecimal professionalTax;
        private BigDecimal incomeTaxTds;
        private BigDecimal otherDeductions;
        private BigDecimal totalDeductions;
        private BigDecimal netSalary;
    }
}
