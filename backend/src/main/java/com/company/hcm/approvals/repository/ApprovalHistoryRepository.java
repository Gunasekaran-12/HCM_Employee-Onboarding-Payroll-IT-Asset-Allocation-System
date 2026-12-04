package com.company.hcm.approvals.repository;

import com.company.hcm.approvals.entity.ApprovalHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApprovalHistoryRepository extends JpaRepository<ApprovalHistory, String> {
    List<ApprovalHistory> findByApprovalRequestIdOrderByActionAtDesc(String approvalRequestId);
}
