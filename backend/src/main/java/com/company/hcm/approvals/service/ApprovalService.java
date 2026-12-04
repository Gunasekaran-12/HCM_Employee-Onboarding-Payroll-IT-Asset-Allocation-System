package com.company.hcm.approvals.service;

import com.company.hcm.approvals.dto.ApprovalDto;
import com.company.hcm.approvals.entity.ApprovalHistory;
import com.company.hcm.approvals.entity.ApprovalRequest;
import com.company.hcm.approvals.repository.ApprovalHistoryRepository;
import com.company.hcm.approvals.repository.ApprovalRequestRepository;
import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ForbiddenOperationException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.notifications.service.NotificationService;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApprovalService {

    private final ApprovalRequestRepository requestRepository;
    private final ApprovalHistoryRepository historyRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public PagedResponse<ApprovalDto.ApprovalResponse> listPending(String category, Pageable pageable) {
        Page<ApprovalRequest> page = (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category))
                ? requestRepository.findByRequestTypeAndStatusOrderByCreatedAtDesc(category.trim().toUpperCase(), "PENDING", pageable)
                : requestRepository.findByStatusOrderByCreatedAtDesc("PENDING", pageable);
        return PagedResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApprovalDto.ApprovalResponse> listAll(String status, Pageable pageable) {
        Page<ApprovalRequest> page = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status))
                ? requestRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase(), pageable)
                : requestRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PagedResponse.from(page, this::toResponse);
    }

    @Transactional
    public ApprovalDto.ApprovalResponse createRequest(ApprovalDto.CreateApprovalRequest dto, UserPrincipal requester) {
        String type = dto.getRequestType().trim().toUpperCase();
        ApprovalRequest req = ApprovalRequest.builder()
                .requestType(type)
                .title(dto.getTitle().trim())
                .description(dto.getDescription())
                .requesterId(requester.getId())
                .requesterName(requester.getFullName())
                .requesterRole(requester.getPrimaryRole())
                .targetEntityType(dto.getTargetEntityType() != null ? dto.getTargetEntityType() : type)
                .targetEntityId(dto.getTargetEntityId())
                .status("PENDING")
                .build();

        ApprovalRequest saved = requestRepository.save(req);
        historyRepository.save(ApprovalHistory.builder()
                .approvalRequestId(saved.getId())
                .action("CREATED")
                .actorId(requester.getId())
                .actorName(requester.getEmail())
                .actorRole(requester.getPrimaryRole())
                .remarks("Approval request submitted.")
                .build());

        auditService.record("APPROVAL_CREATED", "APPROVAL", saved.getId(),
                "Submitted approval request '" + saved.getTitle() + "' (" + type + ")");
        notificationService.broadcast("New Approval Request",
                saved.getTitle() + " submitted by " + saved.getRequesterName(),
                "ACTION_REQUIRED", "/approvals");

        return toResponse(saved);
    }

    @Transactional
    public ApprovalDto.ApprovalResponse decide(String id, String rawAction, String remarks, UserPrincipal actor) {
        ApprovalRequest item = requestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found: " + id));

        if (!"PENDING".equals(item.getStatus())) {
            throw new ConflictException("Approval request is already finalized with status: " + item.getStatus());
        }

        verifyDecisionAuthority(item.getRequestType(), actor);

        String action = normalizeDecision(rawAction);
        item.setStatus(action);
        item.setApproverId(actor.getId());
        item.setApproverName(actor.getEmail());
        item.setDecisionAt(LocalDateTime.now());
        item.setRemarks(remarks);

        ApprovalRequest updated = requestRepository.save(item);

        historyRepository.save(ApprovalHistory.builder()
                .approvalRequestId(updated.getId())
                .action(action)
                .actorId(actor.getId())
                .actorName(actor.getEmail())
                .actorRole(actor.getPrimaryRole())
                .remarks(remarks)
                .build());

        auditService.record("APPROVAL_" + action, updated.getTargetEntityType(),
                updated.getTargetEntityId() != null ? updated.getTargetEntityId() : updated.getId(),
                action + " approval '" + updated.getTitle() + "'" + (remarks != null ? ". Remarks: " + remarks : ""));

        if (updated.getRequesterId() != null) {
            notificationService.notifyUser(updated.getRequesterId(),
                    "Request " + action,
                    "Your request '" + updated.getTitle() + "' was " + action.toLowerCase() + ".",
                    "APPROVED".equals(action) ? "SUCCESS" : "WARNING",
                    "/approvals");
        }

        return toResponse(updated);
    }

    @Transactional(readOnly = true)
    public List<ApprovalHistory> getHistory(String id) {
        if (!requestRepository.existsById(id)) {
            throw new ResourceNotFoundException("Approval request not found: " + id);
        }
        return historyRepository.findByApprovalRequestIdOrderByActionAtDesc(id);
    }

    private void verifyDecisionAuthority(String requestType, UserPrincipal actor) {
        if (actor.hasAnyRole("SUPER_ADMIN")) {
            return;
        }
        boolean allowed = switch (requestType.toUpperCase()) {
            case "ONBOARDING", "DOCUMENT_VERIFICATION" -> actor.hasAnyRole("HR_ADMIN", "HR_MANAGER");
            case "PAYROLL", "SALARY_MODIFICATION" -> actor.hasAnyRole("FINANCE_ADMIN", "FINANCE_MANAGER");
            case "ASSET", "ASSET_ALLOCATION", "ASSET_RETURN" -> actor.hasAnyRole("IT_ADMIN");
            default -> false;
        };
        if (!allowed) {
            throw new ForbiddenOperationException("Your role (" + actor.getPrimaryRole() + ") is not authorized to approve " + requestType + " requests.");
        }
    }

    private String normalizeDecision(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("Decision action (APPROVE or REJECT) is required.");
        }
        return switch (raw.trim().toUpperCase()) {
            case "APPROVE", "APPROVED" -> "APPROVED";
            case "REJECT", "REJECTED" -> "REJECTED";
            case "CANCEL", "CANCELLED" -> "CANCELLED";
            default -> throw new BusinessException("Invalid approval action: " + raw);
        };
    }

    private ApprovalDto.ApprovalResponse toResponse(ApprovalRequest r) {
        return ApprovalDto.ApprovalResponse.builder()
                .id(r.getId())
                .category(r.getRequestType())
                .requestType(r.getRequestType())
                .title(r.getTitle())
                .description(r.getDescription())
                .requesterName(r.getRequesterName())
                .requesterRole(r.getRequesterRole())
                .requestedAt(r.getCreatedAt())
                .status(r.getStatus())
                .targetEntityType(r.getTargetEntityType())
                .targetEntityId(r.getTargetEntityId())
                .decisionBy(r.getApproverName())
                .decisionAt(r.getDecisionAt())
                .decisionReason(r.getRemarks())
                .build();
    }
}
