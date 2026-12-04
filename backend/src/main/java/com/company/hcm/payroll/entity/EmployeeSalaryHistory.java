package com.company.hcm.payroll.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_salary_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeSalaryHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "employee_id", nullable = false)
    private String employeeId;

    private String salaryStructureId;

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
    private BigDecimal pfDeduction;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal ptDeduction;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tdsDeduction;

    @Column(nullable = false)
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @Column(length = 150)
    private String approvedBy;

    @Column(length = 500)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
