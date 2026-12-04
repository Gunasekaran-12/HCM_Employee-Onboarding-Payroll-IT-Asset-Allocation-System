package com.company.hcm.payroll.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "salary_structures")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryStructure {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    private String departmentId;

    @Column(nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal basicPercent = new BigDecimal("50.00");

    @Column(nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal hraPercent = new BigDecimal("25.00");

    @Column(nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal allowancePercent = new BigDecimal("25.00");

    @Column(nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal pfPercent = new BigDecimal("12.00");

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal professionalTax = new BigDecimal("200.00");

    @Column(nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal defaultTdsPercent = new BigDecimal("10.00");

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void onPrePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
    }

    @PreUpdate
    public void onPreUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
