package com.company.hcm.assets.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ForbiddenOperationException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.notifications.service.NotificationService;
import com.company.hcm.assets.dto.AssetDto;
import com.company.hcm.assets.entity.Asset;
import com.company.hcm.assets.entity.AssetAllocation;
import com.company.hcm.assets.entity.AssetCategory;
import com.company.hcm.assets.entity.AssetMaintenance;
import com.company.hcm.assets.repository.AssetAllocationRepository;
import com.company.hcm.assets.repository.AssetCategoryRepository;
import com.company.hcm.assets.repository.AssetMaintenanceRepository;
import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AssetService {

    private static final Set<String> VALID_CONDITIONS = Set.of("NEW", "EXCELLENT", "GOOD", "FAIR", "DAMAGED");

    private final AssetRepository assetRepository;
    private final AssetCategoryRepository categoryRepository;
    private final AssetAllocationRepository allocationRepository;
    private final AssetMaintenanceRepository maintenanceRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public List<AssetCategory> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public PagedResponse<AssetDto.AssetResponse> listAssets(
            String search, String type, String status, Pageable pageable, UserPrincipal principal
    ) {
        boolean canViewAll = principal.hasAnyRole("SUPER_ADMIN", "IT_ADMIN", "IT_SUPPORT", "HR_ADMIN", "FINANCE_ADMIN");
        if (!canViewAll) {
            Employee self = employeeRepository.findByUserId(principal.getId())
                    .or(() -> employeeRepository.findByEmailIgnoreCase(principal.getEmail()))
                    .orElse(null);
            List<AssetDto.AssetResponse> own = (self == null)
                    ? List.of()
                    : assetRepository.findByAllocatedEmployeeId(self.getId()).stream()
                            .map(a -> toResponse(a, false))
                            .toList();
            return PagedResponse.from(new PageImpl<>(own, pageable, own.size()));
        }

        String s = (search != null && !search.isBlank()) ? search.trim() : null;
        String cat = (type != null && !type.isBlank() && !"ALL".equalsIgnoreCase(type)) ? normalizeCategoryCode(type) : null;
        String st = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) ? normalizeStatus(status) : null;

        Page<Asset> page = assetRepository.findWithFilters(s, cat, st, pageable);
        return PagedResponse.from(page, a -> toResponse(a, false));
    }

    @Transactional(readOnly = true)
    public AssetDto.AssetResponse getAssetById(String id, UserPrincipal principal) {
        Asset asset = assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + id));

        boolean canViewAll = principal.hasAnyRole("SUPER_ADMIN", "IT_ADMIN", "IT_SUPPORT", "HR_ADMIN");
        if (!canViewAll) {
            Employee self = employeeRepository.findByUserId(principal.getId())
                    .or(() -> employeeRepository.findByEmailIgnoreCase(principal.getEmail()))
                    .orElse(null);
            if (self == null || !self.getId().equals(asset.getAllocatedEmployeeId())) {
                throw new ForbiddenOperationException("You are only authorized to inspect IT assets assigned to you.");
            }
        }
        return toResponse(asset, true);
    }

    @Transactional
    public AssetDto.AssetResponse createAsset(AssetDto.CreateAssetRequest request, UserPrincipal actor) {
        String tag = request.getAssetTag().trim().toUpperCase();
        String serial = request.getSerialNumber().trim().toUpperCase();

        if (assetRepository.existsByAssetTagIgnoreCase(tag)) {
            throw new ConflictException("Asset tag already exists: " + tag);
        }
        if (assetRepository.existsBySerialNumberIgnoreCase(serial)) {
            throw new ConflictException("Serial number already exists: " + serial);
        }

        AssetCategory category = resolveCategory(request.getType());
        String condition = request.getCondition() != null ? request.getCondition().trim().toUpperCase() : "NEW";
        validateCondition(condition);

        Asset asset = Asset.builder()
                .assetTag(tag)
                .serialNumber(serial)
                .name(request.getName().trim())
                .category(category)
                .manufacturer(request.getManufacturer())
                .model(request.getModel().trim())
                .specifications(request.getSpecifications())
                .location(request.getLocation() != null ? request.getLocation() : "HQ IT Inventory")
                .condition(condition)
                .status("AVAILABLE")
                .purchaseDate(request.getPurchaseDate() != null ? request.getPurchaseDate() : LocalDate.now())
                .warrantyExpiry(request.getWarrantyExpiry())
                .purchaseCost(request.getPurchaseCost())
                .build();

        Asset saved = assetRepository.save(asset);
        auditService.record("REGISTER_ASSET", "ASSET", saved.getId(),
                "Registered IT asset " + saved.getAssetTag() + " (" + saved.getName() + ")");

        return toResponse(saved, true);
    }

    @Transactional
    public AssetDto.AssetResponse allocateAsset(String assetId, AssetDto.AllocateAssetRequest request, UserPrincipal actor) {
        // Pessimistic row lock prevents two concurrent transactions allocating the same asset simultaneously
        Asset asset = assetRepository.findByIdForUpdate(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + assetId));

        if (!"AVAILABLE".equals(asset.getStatus())) {
            throw new ConflictException("Asset " + asset.getAssetTag() + " cannot be allocated. Current status: " + asset.getStatus());
        }

        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.getEmployeeId()));

        if ("TERMINATED".equals(employee.getStatus()) || "INACTIVE".equals(employee.getStatus())) {
            throw new BusinessException("Cannot allocate company assets to a terminated or inactive employee.");
        }

        LocalDate today = LocalDate.now();
        asset.setStatus("ALLOCATED");
        asset.setAllocatedEmployeeId(employee.getId());
        asset.setAllocatedDate(today);
        asset.setExpectedReturnDate(request.getExpectedReturnDate());

        AssetAllocation allocation = AssetAllocation.builder()
                .assetId(asset.getId())
                .employeeId(employee.getId())
                .allocatedByUserId(actor.getId())
                .allocatedDate(today)
                .expectedReturnDate(request.getExpectedReturnDate())
                .status("ACTIVE")
                .notes(request.getNotes())
                .build();

        allocationRepository.save(allocation);
        Asset updated = assetRepository.save(asset);

        auditService.record("ALLOCATE_ASSET", "ASSET", updated.getId(),
                "Allocated " + updated.getAssetTag() + " to " + employee.getFullName() + " (" + employee.getEmployeeCode() + ")");
        if (employee.getUserId() != null) {
            notificationService.notifyUser(employee.getUserId(), "IT Asset Allocated",
                    updated.getName() + " (" + updated.getAssetTag() + ") has been assigned to you.",
                    "INFO", "/assets/" + updated.getId());
        }

        return toResponse(updated, true);
    }

    @Transactional
    public AssetDto.AssetResponse returnAsset(String assetId, AssetDto.ReturnAssetRequest request, UserPrincipal actor) {
        Asset asset = assetRepository.findByIdForUpdate(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + assetId));

        if (!"ALLOCATED".equals(asset.getStatus())) {
            throw new ConflictException("Asset " + asset.getAssetTag() + " is not currently allocated.");
        }

        String returnCondition = request.getCondition().trim().toUpperCase();
        validateCondition(returnCondition);

        LocalDate today = LocalDate.now();
        allocationRepository.findFirstByAssetIdAndStatusOrderByCreatedAtDesc(asset.getId(), "ACTIVE")
                .ifPresent(alloc -> {
                    alloc.setReturnedDate(today);
                    alloc.setReturnCondition(returnCondition);
                    alloc.setStatus("RETURNED");
                    if (request.getNotes() != null && !request.getNotes().isBlank()) {
                        alloc.setNotes(alloc.getNotes() != null
                                ? alloc.getNotes() + " | Return: " + request.getNotes()
                                : request.getNotes());
                    }
                    allocationRepository.save(alloc);
                });

        asset.setAllocatedEmployeeId(null);
        asset.setAllocatedDate(null);
        asset.setExpectedReturnDate(null);
        asset.setCondition(returnCondition);

        if (Boolean.TRUE.equals(request.getSendToMaintenance())) {
            asset.setStatus("UNDER_MAINTENANCE");
        } else if ("DAMAGED".equals(returnCondition)) {
            asset.setStatus("DAMAGED");
        } else {
            asset.setStatus("AVAILABLE");
        }

        Asset updated = assetRepository.save(asset);
        auditService.record("RETURN_ASSET", "ASSET", updated.getId(),
                "Returned " + updated.getAssetTag() + " with condition " + returnCondition + " -> status " + updated.getStatus());

        return toResponse(updated, true);
    }

    @Transactional
    public AssetMaintenance recordMaintenance(String assetId, AssetDto.MaintenanceRequest request, UserPrincipal actor) {
        Asset asset = assetRepository.findByIdForUpdate(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + assetId));

        if ("ALLOCATED".equals(asset.getStatus())) {
            throw new ConflictException("Please return the allocated asset before logging maintenance.");
        }

        asset.setStatus("UNDER_MAINTENANCE");
        assetRepository.save(asset);

        AssetMaintenance maintenance = AssetMaintenance.builder()
                .assetId(asset.getId())
                .issueDescription(request.getIssueDescription().trim())
                .vendorName(request.getVendorName())
                .maintenanceCost(request.getMaintenanceCost() != null ? request.getMaintenanceCost() : BigDecimal.ZERO)
                .startedAt(LocalDate.now())
                .status("IN_PROGRESS")
                .recordedBy(actor.getEmail())
                .notes(request.getNotes())
                .build();

        AssetMaintenance saved = maintenanceRepository.save(maintenance);
        auditService.record("ASSET_MAINTENANCE_START", "ASSET", asset.getId(),
                "Logged maintenance for " + asset.getAssetTag() + ": " + saved.getIssueDescription());
        return saved;
    }

    @Transactional
    public AssetMaintenance completeMaintenance(String maintenanceId, AssetDto.CompleteMaintenanceRequest request, UserPrincipal actor) {
        AssetMaintenance maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found."));

        if ("COMPLETED".equals(maintenance.getStatus())) {
            throw new ConflictException("Maintenance ticket is already closed.");
        }

        Asset asset = assetRepository.findByIdForUpdate(maintenance.getAssetId())
                .orElseThrow(() -> new ResourceNotFoundException("Associated asset not found."));

        String resolvedCond = (request != null && request.getResolvedCondition() != null)
                ? request.getResolvedCondition().trim().toUpperCase()
                : "GOOD";
        validateCondition(resolvedCond);

        maintenance.setStatus("COMPLETED");
        maintenance.setCompletedAt(LocalDate.now());
        if (request != null && request.getMaintenanceCost() != null) {
            maintenance.setMaintenanceCost(request.getMaintenanceCost());
        }
        if (request != null && request.getNotes() != null) {
            maintenance.setNotes(request.getNotes());
        }

        asset.setCondition(resolvedCond);
        asset.setStatus("DAMAGED".equals(resolvedCond) ? "DAMAGED" : "AVAILABLE");
        assetRepository.save(asset);
        AssetMaintenance saved = maintenanceRepository.save(maintenance);

        auditService.record("ASSET_MAINTENANCE_COMPLETE", "ASSET", asset.getId(),
                "Completed maintenance for " + asset.getAssetTag() + "; asset status -> " + asset.getStatus());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<AssetDto.AssetAllocationHistoryDto> getAllocationHistory(String assetId) {
        if (!assetRepository.existsById(assetId)) {
            throw new ResourceNotFoundException("Asset not found: " + assetId);
        }
        return allocationRepository.findByAssetIdOrderByCreatedAtDesc(assetId).stream()
                .map(this::toHistoryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AssetMaintenance> getMaintenanceHistory(String assetId) {
        if (!assetRepository.existsById(assetId)) {
            throw new ResourceNotFoundException("Asset not found: " + assetId);
        }
        return maintenanceRepository.findByAssetIdOrderByStartedAtDesc(assetId);
    }

    public AssetDto.AssetResponse toResponse(Asset asset, boolean includeHistory) {
        String assigneeName = null;
        if (asset.getAllocatedEmployeeId() != null) {
            assigneeName = employeeRepository.findById(asset.getAllocatedEmployeeId())
                    .map(Employee::getFullName)
                    .orElse(null);
        }

        List<AssetDto.AssetAllocationHistoryDto> historyList = includeHistory
                ? allocationRepository.findByAssetIdOrderByCreatedAtDesc(asset.getId()).stream().map(this::toHistoryDto).toList()
                : null;

        return AssetDto.AssetResponse.builder()
                .id(asset.getId())
                .assetTag(asset.getAssetTag())
                .serialNumber(asset.getSerialNumber())
                .name(asset.getName())
                .type(asset.getCategory() != null ? asset.getCategory().getCode() : "OTHER")
                .categoryName(asset.getCategory() != null ? asset.getCategory().getName() : "Other equipment")
                .manufacturer(asset.getManufacturer())
                .model(asset.getModel())
                .specifications(asset.getSpecifications())
                .location(asset.getLocation())
                .condition(asset.getCondition())
                .status(asset.getStatus())
                .allocatedEmployeeId(asset.getAllocatedEmployeeId())
                .allocatedEmployeeName(assigneeName)
                .allocatedDate(asset.getAllocatedDate())
                .expectedReturnDate(asset.getExpectedReturnDate())
                .purchaseDate(asset.getPurchaseDate())
                .warrantyExpiry(asset.getWarrantyExpiry())
                .purchaseCost(asset.getPurchaseCost())
                .createdAt(asset.getCreatedAt())
                .history(historyList)
                .build();
    }

    private AssetDto.AssetAllocationHistoryDto toHistoryDto(AssetAllocation aa) {
        String empName = employeeRepository.findById(aa.getEmployeeId()).map(Employee::getFullName).orElse(aa.getEmployeeId());
        return AssetDto.AssetAllocationHistoryDto.builder()
                .id(aa.getId())
                .employeeId(aa.getEmployeeId())
                .employeeName(empName)
                .allocatedDate(aa.getAllocatedDate())
                .expectedReturnDate(aa.getExpectedReturnDate())
                .returnedDate(aa.getReturnedDate())
                .allocatedBy(aa.getAllocatedByUserId())
                .returnCondition(aa.getReturnCondition())
                .status(aa.getStatus())
                .notes(aa.getNotes())
                .build();
    }

    private AssetCategory resolveCategory(String input) {
        String code = normalizeCategoryCode(input);
        return categoryRepository.findByCodeIgnoreCase(code)
                .or(() -> categoryRepository.findById(input.trim()))
                .or(() -> categoryRepository.findByNameIgnoreCase(input.trim()))
                .orElseThrow(() -> new BusinessException("Unsupported asset category: " + input));
    }

    private String normalizeCategoryCode(String raw) {
        if (raw == null) return "OTHER";
        String upper = raw.trim().toUpperCase();
        return switch (upper) {
            case "MOBILE_DEVICE", "MOBILE" -> "MOBILE_PHONE";
            case "PERIPHERAL", "SOFTWARE_LICENSE" -> "OTHER";
            default -> upper;
        };
    }

    private String normalizeStatus(String raw) {
        String upper = raw.trim().toUpperCase();
        return "IN_MAINTENANCE".equals(upper) ? "UNDER_MAINTENANCE" : upper;
    }

    private void validateCondition(String condition) {
        if (!VALID_CONDITIONS.contains(condition)) {
            throw new BusinessException("Invalid condition: " + condition + ". Allowed: " + VALID_CONDITIONS);
        }
    }
}
