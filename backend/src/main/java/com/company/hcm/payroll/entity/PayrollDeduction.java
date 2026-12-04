package com.company.hcm.payroll.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "payroll_deductions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollDeduction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "payslip_id", nullable = false)
    private String payslipId;

    @Column(nullable = false, length = 100)
    private String componentName;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
}
