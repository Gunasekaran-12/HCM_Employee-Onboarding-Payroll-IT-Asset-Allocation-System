package com.company.hcm.intelligence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_skills")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String employeeId;

    @Column(nullable = false, length = 36)
    private String skillId;

    @Column(nullable = false, length = 20)
    private String proficiencyLevel; // BEGINNER, INTERMEDIATE, ADVANCED, EXPERT

    @Column(nullable = false, precision = 4, scale = 1)
    @Builder.Default
    private BigDecimal yearsExperience = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private boolean targetInterest = false;

    @Column(nullable = false)
    private LocalDateTime lastAssessedAt;

    @PrePersist
    @PreUpdate
    public void onTouch() {
        this.lastAssessedAt = LocalDateTime.now();
    }
}
