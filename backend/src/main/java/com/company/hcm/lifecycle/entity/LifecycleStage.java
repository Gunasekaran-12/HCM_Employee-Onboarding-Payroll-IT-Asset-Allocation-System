package com.company.hcm.lifecycle.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "lifecycle_stages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LifecycleStage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(length = 36)
    private String employeeId;

    @Column(length = 36)
    private String onboardingId;

    @Column(nullable = false, length = 40)
    private String stageCode; // PRE_JOINING, ONBOARDING, ACTIVE_SERVICE, MOBILITY_TRANSFER, EXIT_CLEARANCE, SEPARATED

    @Column(nullable = false, length = 30)
    private String stageStatus; // PENDING, IN_PROGRESS, BLOCKED, COMPLETED

    @Column(nullable = false)
    @Builder.Default
    private int readinessScore = 0;

    @Column(length = 80)
    private String blockingDepartment;

    @Column(length = 500)
    private String blockingReason;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void onPrePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (this.startedAt == null) this.startedAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
    }

    @PreUpdate
    public void onPreUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
