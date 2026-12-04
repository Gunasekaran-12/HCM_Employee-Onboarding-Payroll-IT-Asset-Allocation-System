package com.company.hcm.approvals.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "approval_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 50)
    private String requestType; // ONBOARDING, DOCUMENT_VERIFICATION, SALARY_MODIFICATION, PAYROLL, ASSET_ALLOCATION, ASSET_RETURN

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    private String requesterId;

    @Column(nullable = false, length = 160)
    private String requesterName;

    @Column(nullable = false, length = 50)
    private String requesterRole;

    private String approverId;

    @Column(length = 160)
    private String approverName;

    @Column(nullable = false, length = 60)
    private String targetEntityType;

    private String targetEntityId;

    @Column(nullable = false, length = 30)
    private String status; // PENDING, APPROVED, REJECTED, CANCELLED

    @Column(length = 1000)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime decisionAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
