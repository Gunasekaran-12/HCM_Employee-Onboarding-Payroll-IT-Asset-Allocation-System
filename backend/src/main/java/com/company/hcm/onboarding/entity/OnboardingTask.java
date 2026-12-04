package com.company.hcm.onboarding.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "onboarding_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnboardingTask {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "onboarding_id", nullable = false)
    @JsonIgnore
    private OnboardingRecord onboardingRecord;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 80)
    private String assignedDepartment;

    private String assignedUserId;

    @Column(nullable = false, length = 50)
    private String ownerRole; // HR, IT, FINANCE, EMPLOYEE

    private LocalDate dueDate;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING"; // PENDING, IN_PROGRESS, COMPLETED

    @JsonProperty("completed")
    @Column(name = "is_completed", nullable = false)
    @Builder.Default
    private boolean isCompleted = false;

    private LocalDateTime completedAt;

    @Column(length = 150)
    private String completedBy;

    @Column(length = 500)
    private String remarks;

    @Column(nullable = false)
    @Builder.Default
    private boolean required = true;

    private LocalDateTime slaDueAt;

    @Column(name = "is_blocked", nullable = false)
    @Builder.Default
    private boolean blocked = false;

    @Column(length = 500)
    private String blockingReason;
}
