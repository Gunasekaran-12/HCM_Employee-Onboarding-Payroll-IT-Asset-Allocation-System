package com.company.hcm.approvals.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "approval_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "approval_request_id", nullable = false)
    private String approvalRequestId;

    @Column(nullable = false, length = 30)
    private String action; // CREATED, APPROVED, REJECTED, CANCELLED

    private String actorId;

    @Column(nullable = false, length = 160)
    private String actorName;

    @Column(nullable = false, length = 50)
    private String actorRole;

    @Column(length = 1000)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime actionAt;

    @PrePersist
    public void onPrePersist() {
        if (this.actionAt == null) this.actionAt = LocalDateTime.now();
    }
}
