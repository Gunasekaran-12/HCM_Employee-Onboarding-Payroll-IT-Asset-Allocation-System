package com.company.hcm.payroll.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "salary_components")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "salary_structure_id", nullable = false)
    private String salaryStructureId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String componentType; // EARNING, DEDUCTION

    @Column(nullable = false, length = 20)
    private String calculationType; // PERCENT_OF_BASIC, PERCENT_OF_GROSS, FIXED

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amountOrPercent;

    @Column(nullable = false)
    @Builder.Default
    private boolean taxable = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
