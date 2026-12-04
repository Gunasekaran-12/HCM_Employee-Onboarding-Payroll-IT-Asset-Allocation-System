package com.company.hcm.approvals.repository;

import com.company.hcm.approvals.entity.ApprovalRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, String> {
    Page<ApprovalRequest> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<ApprovalRequest> findByRequestTypeAndStatusOrderByCreatedAtDesc(String requestType, String status, Pageable pageable);
    Page<ApprovalRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(String status);
    long countByRequestTypeAndStatus(String requestType, String status);
}
