package com.company.hcm.employee.service;

import com.company.hcm.assets.dto.AssetDto;
import com.company.hcm.assets.entity.Asset;
import com.company.hcm.assets.entity.AssetExitRecovery;
import com.company.hcm.assets.repository.AssetExitRecoveryRepository;
import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.assets.service.AssetService;
import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ForbiddenOperationException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.department.entity.Department;
import com.company.hcm.department.entity.Designation;
import com.company.hcm.department.repository.DepartmentRepository;
import com.company.hcm.department.repository.DesignationRepository;
import com.company.hcm.employee.dto.EmployeeMobilityDto;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.entity.EmployeeExit;
import com.company.hcm.employee.entity.EmployeeHistory;
import com.company.hcm.employee.entity.EmployeeTransfer;
import com.company.hcm.employee.repository.EmployeeExitRepository;
import com.company.hcm.employee.repository.EmployeeHistoryRepository;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.employee.repository.EmployeeTransferRepository;
import com.company.hcm.integration.service.DomainEventService;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class EmployeeMobilityService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeTransferRepository transferRepository;
    private final EmployeeExitRepository exitRepository;
    private final EmployeeHistoryRepository historyRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final AssetRepository assetRepository;
    private final AssetExitRecoveryRepository exitRecoveryRepository;
    private final EmployeeService employeeService;
    private final AssetService assetService;
    private final AuditService auditService;
    private final DomainEventService domainEventService;

    @Transactional
    public EmployeeMobilityDto.TransferResponse initiateTransferOrPromotion(
            String employeeId,
            EmployeeMobilityDto.CreateTransferRequest request,
            UserPrincipal actor
    ) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));

        if ("TERMINATED".equals(employee.getStatus()) || "INACTIVE".equals(employee.getStatus())) {
            throw new BusinessException("Cannot initiate transfer or promotion for inactive/terminated employee.");
        }

        String changeType = request.getChangeType().trim().toUpperCase();
        if (!Set.of("TRANSFER", "PROMOTION", "TRANSFER_AND_PROMOTION").contains(changeType)) {
            throw new BusinessException("Unsupported changeType: " + changeType);
        }

        Department toDept = employeeService.resolveDepartment(request.getTargetDepartment());
        Designation toDesig = employeeService.resolveDesignation(request.getTargetDesignation(), toDept);

        EmployeeTransfer transfer = EmployeeTransfer.builder()
                .employeeId(employee.getId())
                .changeType(changeType)
                .fromDepartmentId(employee.getDepartment().getId())
                .toDepartmentId(toDept.getId())
                .fromDesignationId(employee.getDesignation().getId())
                .toDesignationId(toDesig.getId())
                .effectiveDate(request.getEffectiveDate() != null ? request.getEffectiveDate() : LocalDate.now())
                .reason(request.getReason().trim())
                .status("PENDING")
                .requestedBy(actor.getEmail())
                .build();

        EmployeeTransfer saved = transferRepository.save(transfer);

        if (Boolean.TRUE.equals(request.getApproveImmediately())) {
            return approveTransfer(saved.getId(), actor);
        }

        auditService.recordWithDiff(
                "REQUEST_" + changeType, "EMPLOYEE", employee.getId(),
                employee.getDepartment().getName() + " / " + employee.getDesignation().getTitle(),
                toDept.getName() + " / " + toDesig.getTitle(),
                saved.getReason(),
                "Requested " + changeType + " for " + employee.getEmployeeCode()
        );
        return toTransferResponse(saved, employee);
    }

    @Transactional
    public EmployeeMobilityDto.TransferResponse approveTransfer(String transferId, UserPrincipal actor) {
        EmployeeTransfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer request not found: " + transferId));

        if (!"PENDING".equals(transfer.getStatus())) {
            throw new ConflictException("Transfer request is already finalized with status: " + transfer.getStatus());
        }

        Employee employee = employeeRepository.findById(transfer.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + transfer.getEmployeeId()));

        Department fromDept = employee.getDepartment();
        Designation fromDesig = employee.getDesignation();
        Department toDept = departmentRepository.findById(transfer.getToDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Target department not found"));
        Designation toDesig = designationRepository.findById(transfer.getToDesignationId())
                .orElseThrow(() -> new ResourceNotFoundException("Target designation not found"));

        String prevState = fromDept.getName() + " | " + fromDesig.getTitle();
        String nextState = toDept.getName() + " | " + toDesig.getTitle();

        employee.setDepartment(toDept);
        employee.setDesignation(toDesig);
        employeeRepository.save(employee);

        transfer.setStatus("COMPLETED");
        transfer.setApprovedBy(actor.getEmail());
        transfer.setApprovedAt(LocalDateTime.now());
        EmployeeTransfer saved = transferRepository.save(transfer);

        historyRepository.save(EmployeeHistory.builder()
                .employeeId(employee.getId())
                .eventType(transfer.getChangeType())
                .previousValue(prevState)
                .newValue(nextState)
                .remarks(transfer.getReason())
                .changedBy(actor.getEmail())
                .build());

        auditService.recordWithDiff(
                "APPROVE_" + transfer.getChangeType(),
                "EMPLOYEE",
                employee.getId(),
                prevState,
                nextState,
                transfer.getReason(),
                "Executed " + transfer.getChangeType() + " for " + employee.getEmployeeCode()
        );

        domainEventService.publishEvent(
                "EMPLOYEE_TRANSFERRED",
                "EMPLOYEE",
                employee.getId(),
                "TRANSFER-" + saved.getId(),
                Map.of(
                        "employeeId", employee.getId(),
                        "employeeCode", employee.getEmployeeCode(),
                        "changeType", saved.getChangeType(),
                        "from", prevState,
                        "to", nextState,
                        "summary", employee.getFullName() + " transitioned from " + prevState + " to " + nextState,
                        "link", "/employees/" + employee.getId()
                )
        );

        return toTransferResponse(saved, employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeMobilityDto.TransferResponse> listTransfersForEmployee(String employeeId, UserPrincipal principal) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));
        verifySelfOrPrivileged(employee, principal);
        return transferRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId).stream()
                .map(t -> toTransferResponse(t, employee))
                .toList();
    }

    @Transactional
    public EmployeeMobilityDto.ExitResponse initiateExit(
            String employeeId,
            EmployeeMobilityDto.InitiateExitRequest request,
            UserPrincipal actor
    ) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));

        if ("TERMINATED".equals(employee.getStatus())) {
            throw new ConflictException("Employee is already separated/terminated.");
        }

        List<Asset> allocatedAssets = assetRepository.findByAllocatedEmployeeId(employee.getId());
        boolean hasAllocatedAssets = !allocatedAssets.isEmpty();

        EmployeeExit exit = EmployeeExit.builder()
                .employeeId(employee.getId())
                .exitType(request.getExitType().trim().toUpperCase())
                .resignationDate(request.getResignationDate() != null ? request.getResignationDate() : LocalDate.now())
                .lastWorkingDay(request.getLastWorkingDay())
                .reason(request.getReason().trim())
                .status(hasAllocatedAssets ? "AWAITING_ASSET_CLEARANCE" : "INITIATED")
                .assetClearanceStatus(hasAllocatedAssets ? "BLOCKED" : "CLEARED")
                .initiatedBy(actor.getEmail())
                .build();

        EmployeeExit savedExit = exitRepository.save(exit);

        for (Asset asset : allocatedAssets) {
            exitRecoveryRepository.save(AssetExitRecovery.builder()
                    .exitId(savedExit.getId())
                    .employeeId(employee.getId())
                    .assetId(asset.getId())
                    .recoveryStatus("PENDING_RETURN")
                    .conditionNotes("Assigned asset flagged for mandatory exit recovery")
                    .build());
        }

        String previousStatus = employee.getStatus();
        employee.setStatus("NOTICE_PERIOD");
        employeeRepository.save(employee);

        historyRepository.save(EmployeeHistory.builder()
                .employeeId(employee.getId())
                .eventType("EXIT_INITIATED")
                .previousValue(previousStatus)
                .newValue("NOTICE_PERIOD")
                .remarks("Exit type: " + savedExit.getExitType() + "; allocated assets: " + allocatedAssets.size())
                .changedBy(actor.getEmail())
                .build());

        auditService.recordWithDiff(
                "INITIATE_EXIT", "EMPLOYEE_EXIT", savedExit.getId(),
                previousStatus, "NOTICE_PERIOD", savedExit.getReason(),
                "Initiated " + savedExit.getExitType() + " for " + employee.getEmployeeCode()
                        + " (" + allocatedAssets.size() + " allocated assets requiring clearance)"
        );

        domainEventService.publishEvent(
                hasAllocatedAssets ? "ASSET_RECOVERY_REQUIRED" : "EMPLOYEE_EXIT_INITIATED",
                "EMPLOYEE_EXIT",
                savedExit.getId(),
                "EXIT-INIT-" + savedExit.getId(),
                Map.of(
                        "employeeId", employee.getId(),
                        "employeeCode", employee.getEmployeeCode(),
                        "pendingAssets", allocatedAssets.size(),
                        "summary", employee.getFullName() + " exit initiated (" + allocatedAssets.size() + " IT assets pending recovery)",
                        "link", "/asset-intelligence"
                )
        );

        return toExitResponse(savedExit, employee);
    }

    @Transactional
    public EmployeeMobilityDto.ExitResponse resolveAssetRecovery(
            String exitId,
            String assetId,
            EmployeeMobilityDto.ResolveAssetRecoveryRequest request,
            UserPrincipal actor
    ) {
        EmployeeExit exit = exitRepository.findById(exitId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee exit record not found: " + exitId));

        AssetExitRecovery recovery = exitRecoveryRepository.findByExitIdAndAssetId(exitId, assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset recovery entry not found for asset " + assetId));

        String nextStatus = request.getRecoveryStatus().trim().toUpperCase();
        if (!Set.of("RETURNED", "LOST", "DAMAGED", "WRITTEN_OFF").contains(nextStatus)) {
            throw new BusinessException("Unsupported recovery status: " + nextStatus);
        }

        String prevRecoveryStatus = recovery.getRecoveryStatus();
        recovery.setRecoveryStatus(nextStatus);
        recovery.setConditionNotes(request.getConditionNotes());
        recovery.setVerifiedBy(actor.getEmail());
        recovery.setVerifiedAt(LocalDateTime.now());
        exitRecoveryRepository.save(recovery);

        if ("RETURNED".equals(nextStatus) || "DAMAGED".equals(nextStatus)) {
            Asset asset = assetRepository.findById(assetId).orElse(null);
            if (asset != null && "ALLOCATED".equals(asset.getStatus())) {
                String returnCondition = "DAMAGED".equals(nextStatus)
                        ? "DAMAGED"
                        : (request.getReturnCondition() != null && !request.getReturnCondition().isBlank()
                            ? request.getReturnCondition().trim().toUpperCase()
                            : "GOOD");
                assetService.returnAsset(
                        assetId,
                        new AssetDto.ReturnAssetRequest(
                                returnCondition,
                                "Recovered via exit clearance (" + exitId + ")",
                                "DAMAGED".equals(nextStatus)
                        ),
                        actor
                );
            }
        }

        long remainingPending = exitRecoveryRepository.countByExitIdAndRecoveryStatus(exitId, "PENDING_RETURN");
        if (remainingPending == 0) {
            exit.setAssetClearanceStatus("CLEARED");
            exitRepository.save(exit);
        }

        auditService.recordWithDiff(
                "RESOLVE_EXIT_ASSET_RECOVERY",
                "ASSET_EXIT_RECOVERY",
                recovery.getId(),
                prevRecoveryStatus,
                nextStatus,
                request.getConditionNotes(),
                "Resolved exit asset clearance for exit " + exitId + " asset " + assetId
        );

        Employee employee = employeeRepository.findById(exit.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
        return toExitResponse(exit, employee);
    }

    @Transactional
    public EmployeeMobilityDto.ExitResponse completeExitClearance(
            String exitId,
            EmployeeMobilityDto.CompleteExitRequest request,
            UserPrincipal actor
    ) {
        EmployeeExit exit = exitRepository.findById(exitId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee exit record not found: " + exitId));

        if ("COMPLETED".equals(exit.getStatus())) {
            throw new ConflictException("Employee exit clearance is already completed.");
        }

        long unreturnedCount = exitRecoveryRepository.countByExitIdAndRecoveryStatus(exitId, "PENDING_RETURN");
        String exceptionReason = request != null && request.getClearanceExceptionReason() != null
                ? request.getClearanceExceptionReason().trim()
                : "";

        if (unreturnedCount > 0 && exceptionReason.isBlank()) {
            throw new ConflictException(
                    "Exit blocked: employee still holds " + unreturnedCount
                            + " unreturned company asset(s). Return all allocated assets or provide an authorized clearance exception reason."
            );
        }

        String clearanceOutcome = unreturnedCount > 0 ? "EXCEPTION_APPROVED" : "CLEARED";
        exit.setAssetClearanceStatus(clearanceOutcome);
        if (!exceptionReason.isBlank()) {
            exit.setClearanceExceptionReason(exceptionReason);
        }
        exit.setStatus("COMPLETED");
        exit.setApprovedBy(actor.getEmail());
        exit.setApprovedAt(LocalDateTime.now());
        EmployeeExit savedExit = exitRepository.save(exit);

        Employee employee = employeeRepository.findById(exit.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
        String prevEmpStatus = employee.getStatus();
        employee.setStatus("TERMINATED");
        employeeRepository.save(employee);

        historyRepository.save(EmployeeHistory.builder()
                .employeeId(employee.getId())
                .eventType("EXIT_COMPLETED")
                .previousValue(prevEmpStatus)
                .newValue("TERMINATED")
                .remarks("Asset clearance: " + clearanceOutcome
                        + (exceptionReason.isBlank() ? "" : " | Exception: " + exceptionReason))
                .changedBy(actor.getEmail())
                .build());

        auditService.recordWithDiff(
                "COMPLETE_EMPLOYEE_EXIT",
                "EMPLOYEE_EXIT",
                savedExit.getId(),
                prevEmpStatus,
                "TERMINATED",
                exceptionReason.isBlank() ? savedExit.getReason() : exceptionReason,
                "Completed exit clearance for " + employee.getEmployeeCode() + " with status " + clearanceOutcome
        );

        domainEventService.publishEvent(
                "EMPLOYEE_SEPARATION_COMPLETED",
                "EMPLOYEE_EXIT",
                savedExit.getId(),
                "EXIT-COMPLETE-" + savedExit.getId(),
                Map.of(
                        "employeeId", employee.getId(),
                        "clearanceStatus", clearanceOutcome,
                        "summary", employee.getFullName() + " separation finalized (" + clearanceOutcome + ")",
                        "link", "/employees/" + employee.getId()
                )
        );

        return toExitResponse(savedExit, employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeMobilityDto.ExitResponse> listAllExits() {
        return exitRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(exit -> {
                    Employee emp = employeeRepository.findById(exit.getEmployeeId()).orElse(null);
                    return toExitResponse(exit, emp);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeMobilityDto.ExitResponse> listExitsForEmployee(String employeeId, UserPrincipal principal) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));
        verifySelfOrPrivileged(employee, principal);
        return exitRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId).stream()
                .map(exit -> toExitResponse(exit, employee))
                .toList();
    }

    private EmployeeMobilityDto.TransferResponse toTransferResponse(EmployeeTransfer t, Employee employee) {
        String fromDept = departmentRepository.findById(t.getFromDepartmentId()).map(Department::getName).orElse(t.getFromDepartmentId());
        String toDept = departmentRepository.findById(t.getToDepartmentId()).map(Department::getName).orElse(t.getToDepartmentId());
        String fromDesig = designationRepository.findById(t.getFromDesignationId()).map(Designation::getTitle).orElse(t.getFromDesignationId());
        String toDesig = designationRepository.findById(t.getToDesignationId()).map(Designation::getTitle).orElse(t.getToDesignationId());

        return EmployeeMobilityDto.TransferResponse.builder()
                .id(t.getId())
                .employeeId(t.getEmployeeId())
                .employeeCode(employee != null ? employee.getEmployeeCode() : null)
                .employeeName(employee != null ? employee.getFullName() : null)
                .changeType(t.getChangeType())
                .fromDepartment(fromDept)
                .toDepartment(toDept)
                .fromDesignation(fromDesig)
                .toDesignation(toDesig)
                .effectiveDate(t.getEffectiveDate())
                .reason(t.getReason())
                .status(t.getStatus())
                .requestedBy(t.getRequestedBy())
                .approvedBy(t.getApprovedBy())
                .approvedAt(t.getApprovedAt())
                .createdAt(t.getCreatedAt())
                .build();
    }

    private EmployeeMobilityDto.ExitResponse toExitResponse(EmployeeExit exit, Employee employee) {
        List<AssetExitRecovery> recoveries = exitRecoveryRepository.findByExitIdOrderByCreatedAtAsc(exit.getId());
        List<EmployeeMobilityDto.AssetRecoveryItemResponse> items = recoveries.stream().map(rec -> {
            Asset asset = assetRepository.findById(rec.getAssetId()).orElse(null);
            return EmployeeMobilityDto.AssetRecoveryItemResponse.builder()
                    .id(rec.getId())
                    .assetId(rec.getAssetId())
                    .assetTag(asset != null ? asset.getAssetTag() : rec.getAssetId())
                    .assetName(asset != null ? asset.getName() : "Asset")
                    .serialNumber(asset != null ? asset.getSerialNumber() : null)
                    .recoveryStatus(rec.getRecoveryStatus())
                    .conditionNotes(rec.getConditionNotes())
                    .verifiedBy(rec.getVerifiedBy())
                    .verifiedAt(rec.getVerifiedAt())
                    .build();
        }).toList();

        return EmployeeMobilityDto.ExitResponse.builder()
                .id(exit.getId())
                .employeeId(exit.getEmployeeId())
                .employeeCode(employee != null ? employee.getEmployeeCode() : null)
                .employeeName(employee != null ? employee.getFullName() : null)
                .exitType(exit.getExitType())
                .resignationDate(exit.getResignationDate())
                .lastWorkingDay(exit.getLastWorkingDay())
                .reason(exit.getReason())
                .status(exit.getStatus())
                .assetClearanceStatus(exit.getAssetClearanceStatus())
                .clearanceExceptionReason(exit.getClearanceExceptionReason())
                .initiatedBy(exit.getInitiatedBy())
                .approvedBy(exit.getApprovedBy())
                .approvedAt(exit.getApprovedAt())
                .createdAt(exit.getCreatedAt())
                .assetRecoveries(items)
                .build();
    }

    private void verifySelfOrPrivileged(Employee employee, UserPrincipal principal) {
        boolean privileged = principal.hasAnyRole(
                "SUPER_ADMIN", "HR_ADMIN", "HR_MANAGER", "FINANCE_ADMIN", "FINANCE_MANAGER", "IT_ADMIN"
        );
        boolean isSelf = principal.getId().equals(employee.getUserId())
                || principal.getEmail().equalsIgnoreCase(employee.getEmail());
        if (!privileged && !isSelf) {
            throw new ForbiddenOperationException("Not authorized to access this employee mobility record.");
        }
    }
}
