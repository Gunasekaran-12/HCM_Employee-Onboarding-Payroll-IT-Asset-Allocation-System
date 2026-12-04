package com.company.hcm.payroll.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payslips")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payslip {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "payroll_run_id", nullable = false)
    private String payrollRunId;

    @Column(name = "employee_id", nullable = false)
    private String employeeId;

    @Column(nullable = false, length = 30)
    private String employeeCode;

    @Column(nullable = false, length = 160)
    private String employeeName;

    @com.fasterxml.jackson.annotation.JsonProperty("department")
    @Column(name = "department_name", nullable = false, length = 100)
    private String departmentName;

    @com.fasterxml.jackson.annotation.JsonProperty("designation")
    @Column(name = "designation_title", nullable = false, length = 120)
    private String designationTitle;

    @Column(length = 40)
    private String bankAccountMasked;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal basicSalary;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal hra;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal specialAllowance;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal conveyanceAllowance;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal bonus = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal grossSalary;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal providentFund;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal professionalTax;

    @Column(name = "income_tax_tds", nullable = false, precision = 19, scale = 2)
    private BigDecimal incomeTaxTds;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal otherDeductions = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalDeductions;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal netSalary;

    @Column(nullable = false, length = 30)
    private String paymentStatus; // PENDING, PROCESSED, PAID, FAILED

    private LocalDateTime paidOn;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
