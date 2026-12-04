package com.company.hcm.employee.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.auth.entity.User;
import com.company.hcm.auth.repository.UserRepository;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ForbiddenOperationException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.common.util.MaskingUtil;
import com.company.hcm.config.AppProperties;
import com.company.hcm.department.entity.Department;
import com.company.hcm.department.entity.Designation;
import com.company.hcm.department.repository.DepartmentRepository;
import com.company.hcm.department.repository.DesignationRepository;
import com.company.hcm.employee.dto.EmployeeDto;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.entity.EmployeeDocument;
import com.company.hcm.employee.entity.EmployeeHistory;
import com.company.hcm.employee.repository.EmployeeDocumentRepository;
import com.company.hcm.employee.repository.EmployeeHistoryRepository;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "DRAFT", "PENDING_APPROVAL", "APPROVED", "ACTIVE", "PROBATION", "NOTICE_PERIOD", "ON_LEAVE", "INACTIVE", "TERMINATED"
    );
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf", "image/png", "image/jpeg"
    );
    private static final long MAX_DOCUMENT_SIZE = 5L * 1024 * 1024;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final AppProperties appProperties;

    @Transactional(readOnly = true)
    public PagedResponse<EmployeeDto.EmployeeResponse> searchEmployees(
            String search, String department, String designation, String status, Pageable pageable
    ) {
        String s = blankToNull(search);
        String d = "ALL".equalsIgnoreCase(department) ? null : blankToNull(department);
        String des = "ALL".equalsIgnoreCase(designation) ? null : blankToNull(designation);
        String st = "ALL".equalsIgnoreCase(status) ? null : blankToNull(status);

        Page<Employee> page = employeeRepository.findWithFilters(s, d, des, st, pageable);
        return PagedResponse.from(page, emp -> toResponse(emp, true));
    }

    @Transactional(readOnly = true)
    public EmployeeDto.EmployeeResponse getEmployeeById(String id, UserPrincipal principal) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));

        boolean isPrivileged = principal.hasAnyRole(
                "SUPER_ADMIN", "HR_ADMIN", "HR_MANAGER", "FINANCE_ADMIN", "FINANCE_MANAGER", "IT_ADMIN"
        );
        boolean isSelf = principal.getId().equals(employee.getUserId())
                || principal.getEmail().equalsIgnoreCase(employee.getEmail());

        if (!isPrivileged && !isSelf) {
            throw new ForbiddenOperationException("You are only authorized to inspect your own employee record.");
        }

        return toResponse(employee, true);
    }

    @Transactional
    public EmployeeDto.EmployeeResponse createEmployee(EmployeeDto.CreateEmployeeRequest request, UserPrincipal actor) {
        String email = request.getEmail().trim().toLowerCase();
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An employee with email " + email + " already exists.");
        }

        String status = request.getStatus() != null ? request.getStatus().trim().toUpperCase() : "ACTIVE";
        validateStatus(status);

        Department department = resolveDepartment(request.getDepartment());
        Designation designation = resolveDesignation(request.getDesignation(), department);

        String employeeCode = generateUniqueEmployeeCode();
        String linkedUserId = userRepository.findByEmail(email).map(User::getId).orElse(null);

        Employee employee = Employee.builder()
                .userId(linkedUserId)
                .employeeCode(employeeCode)
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(email)
                .phone(request.getPhone().trim())
                .department(department)
                .designation(designation)
                .reportingManagerId(blankToNull(request.getReportingManagerId()))
                .joiningDate(request.getJoiningDate())
                .employmentType(request.getEmploymentType() != null ? request.getEmploymentType().trim().toUpperCase() : "FULL_TIME")
                .status(status)
                .panNumber(blankToNull(request.getPanNumber()))
                .aadhaarNumber(blankToNull(request.getAadhaarNumber()))
                .bankAccountNumber(blankToNull(request.getBankAccountNumber()))
                .bankIfsc(blankToNull(request.getBankIfsc()))
                .bankName(blankToNull(request.getBankName()))
                .build();

        Employee saved = employeeRepository.save(employee);
        recordHistory(saved.getId(), "CREATED", null, saved.getStatus(), "Employee profile created", actor.getEmail());
        auditService.record("CREATE_EMPLOYEE", "EMPLOYEE", saved.getId(),
                "Created employee " + saved.getFullName() + " (" + saved.getEmployeeCode() + ")");

        return toResponse(saved, true);
    }

    @Transactional
    public EmployeeDto.EmployeeResponse updateEmployee(String id, EmployeeDto.UpdateEmployeeRequest request, UserPrincipal actor) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));

        if (request.getFirstName() != null && !request.getFirstName().isBlank()) employee.setFirstName(request.getFirstName().trim());
        if (request.getLastName() != null && !request.getLastName().isBlank()) employee.setLastName(request.getLastName().trim());
        if (request.getPhone() != null && !request.getPhone().isBlank()) employee.setPhone(request.getPhone().trim());
        if (request.getDepartment() != null && !request.getDepartment().isBlank()) {
            Department dept = resolveDepartment(request.getDepartment());
            employee.setDepartment(dept);
            if (request.getDesignation() != null && !request.getDesignation().isBlank()) {
                employee.setDesignation(resolveDesignation(request.getDesignation(), dept));
            }
        } else if (request.getDesignation() != null && !request.getDesignation().isBlank()) {
            employee.setDesignation(resolveDesignation(request.getDesignation(), employee.getDepartment()));
        }
        if (request.getJoiningDate() != null) employee.setJoiningDate(request.getJoiningDate());
        if (request.getEmploymentType() != null && !request.getEmploymentType().isBlank()) {
            employee.setEmploymentType(request.getEmploymentType().trim().toUpperCase());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            String nextStatus = request.getStatus().trim().toUpperCase();
            validateStatus(nextStatus);
            employee.setStatus(nextStatus);
        }
        if (request.getReportingManagerId() != null) employee.setReportingManagerId(blankToNull(request.getReportingManagerId()));
        if (request.getPanNumber() != null) employee.setPanNumber(blankToNull(request.getPanNumber()));
        if (request.getAadhaarNumber() != null) employee.setAadhaarNumber(blankToNull(request.getAadhaarNumber()));
        if (request.getBankAccountNumber() != null) employee.setBankAccountNumber(blankToNull(request.getBankAccountNumber()));
        if (request.getBankIfsc() != null) employee.setBankIfsc(blankToNull(request.getBankIfsc()));
        if (request.getBankName() != null) employee.setBankName(blankToNull(request.getBankName()));

        Employee saved = employeeRepository.save(employee);
        recordHistory(saved.getId(), "PROFILE_UPDATED", null, saved.getDepartment().getName() + " / " + saved.getDesignation().getTitle(),
                "Employee details updated", actor.getEmail());
        auditService.record("UPDATE_EMPLOYEE", "EMPLOYEE", saved.getId(), "Updated employee " + saved.getEmployeeCode());

        return toResponse(saved, true);
    }

    @Transactional
    public EmployeeDto.EmployeeResponse updateStatus(String id, EmployeeDto.UpdateStatusRequest request, UserPrincipal actor) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));

        String nextStatus = request.getStatus().trim().toUpperCase();
        validateStatus(nextStatus);

        String previousStatus = employee.getStatus();
        employee.setStatus(nextStatus);
        Employee saved = employeeRepository.save(employee);

        recordHistory(saved.getId(), "STATUS_CHANGE", previousStatus, nextStatus, request.getReason(), actor.getEmail());
        auditService.record("CHANGE_EMPLOYEE_STATUS", "EMPLOYEE", saved.getId(),
                "Status changed from " + previousStatus + " to " + nextStatus + (request.getReason() != null ? " (" + request.getReason() + ")" : ""));

        return toResponse(saved, true);
    }

    @Transactional
    public void deactivateOrDeleteEmployee(String id, UserPrincipal actor) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));

        String previous = employee.getStatus();
        employee.setStatus("TERMINATED");
        employeeRepository.save(employee);

        recordHistory(employee.getId(), "TERMINATED", previous, "TERMINATED", "Employee record deactivated", actor.getEmail());
        auditService.record("TERMINATE_EMPLOYEE", "EMPLOYEE", employee.getId(),
                "Soft-terminated employee " + employee.getEmployeeCode());
    }

    @Transactional(readOnly = true)
    public List<EmployeeHistory> getHistory(String employeeId, UserPrincipal principal) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        verifySelfOrPrivileged(employee, principal);
        return historyRepository.findByEmployeeIdOrderByChangedAtDesc(employeeId);
    }

    @Transactional
    public EmployeeDto.EmployeeDocumentResponse uploadDocument(
            String employeeId, String documentType, MultipartFile file, UserPrincipal principal
    ) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        verifySelfOrPrivileged(employee, principal);

        if (file == null || file.isEmpty()) {
            throw new BusinessException("Document file cannot be empty.");
        }
        if (file.getSize() > MAX_DOCUMENT_SIZE) {
            throw new BusinessException("File exceeds maximum 5MB limit.", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessException("Unsupported file format. Allowed formats: PDF, PNG, JPEG.");
        }

        String originalName = Paths.get(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document")
                .getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");

        try {
            Path uploadRoot = Paths.get(appProperties.getStorage().getUploadDir(), employeeId).toAbsolutePath().normalize();
            Files.createDirectories(uploadRoot);
            String storedFilename = UUID.randomUUID() + "_" + originalName;
            Path targetPath = uploadRoot.resolve(storedFilename).normalize();
            if (!targetPath.startsWith(uploadRoot)) {
                throw new BusinessException("Invalid file destination path.");
            }
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            EmployeeDocument doc = EmployeeDocument.builder()
                    .employeeId(employeeId)
                    .documentType(documentType.trim().toUpperCase())
                    .fileName(originalName)
                    .contentType(contentType)
                    .fileSize(file.getSize())
                    .storagePath(targetPath.toString())
                    .verificationStatus("PENDING")
                    .build();

            EmployeeDocument saved = documentRepository.save(doc);
            auditService.record("UPLOAD_DOCUMENT", "EMPLOYEE_DOCUMENT", saved.getId(),
                    "Uploaded " + saved.getDocumentType() + " document (" + originalName + ") for " + employee.getEmployeeCode());

            return toDocResponse(saved);
        } catch (IOException e) {
            throw new BusinessException("Failed to persist uploaded document securely.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto.EmployeeDocumentResponse> listDocuments(String employeeId, UserPrincipal principal) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        verifySelfOrPrivileged(employee, principal);
        return documentRepository.findByEmployeeIdOrderByUploadedAtDesc(employeeId).stream()
                .map(this::toDocResponse)
                .toList();
    }

    @Transactional
    public EmployeeDto.EmployeeDocumentResponse verifyDocument(
            String documentId, EmployeeDto.VerifyDocumentRequest request, UserPrincipal actor
    ) {
        EmployeeDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));

        String status = request.getVerificationStatus().trim().toUpperCase();
        if (!"VERIFIED".equals(status) && !"REJECTED".equals(status)) {
            throw new BusinessException("Verification status must be VERIFIED or REJECTED.");
        }

        doc.setVerificationStatus(status);
        doc.setVerifiedBy(actor.getEmail());
        doc.setVerifiedAt(LocalDateTime.now());
        doc.setRemarks(request.getRemarks());

        EmployeeDocument saved = documentRepository.save(doc);
        auditService.record("VERIFY_DOCUMENT", "EMPLOYEE_DOCUMENT", saved.getId(),
                "Document " + saved.getFileName() + " marked as " + status);
        return toDocResponse(saved);
    }

    @Transactional(readOnly = true)
    public DocumentDownload loadDocument(String documentId, UserPrincipal principal) {
        EmployeeDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
        Employee employee = employeeRepository.findById(doc.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        verifySelfOrPrivileged(employee, principal);

        try {
            Path path = Paths.get(doc.getStoragePath()).normalize();
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Stored document file is unavailable.");
            }
            return new DocumentDownload(doc.getFileName(), doc.getContentType(), resource);
        } catch (IOException ex) {
            throw new ResourceNotFoundException("Stored document file could not be loaded.");
        }
    }

    public record DocumentDownload(String fileName, String contentType, Resource resource) {}

    public Department resolveDepartment(String departmentInput) {
        if (departmentInput == null || departmentInput.isBlank()) {
            throw new BusinessException("Department is required.");
        }
        String trimmed = departmentInput.trim();
        String spaced = trimmed.replace('_', ' ');
        String normalizedCode = "IT_SUPPORT".equalsIgnoreCase(trimmed) ? "IT" : trimmed;
        return departmentRepository.findById(trimmed)
                .or(() -> departmentRepository.findByNameIgnoreCase(trimmed))
                .or(() -> departmentRepository.findByNameIgnoreCase(spaced))
                .or(() -> departmentRepository.findByCodeIgnoreCase(normalizedCode))
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + trimmed));
    }

    public Designation resolveDesignation(String designationInput, Department department) {
        if (designationInput == null || designationInput.isBlank()) {
            throw new BusinessException("Designation is required.");
        }
        String trimmed = designationInput.trim();
        return designationRepository.findById(trimmed)
                .or(() -> designationRepository.findByTitleIgnoreCase(trimmed))
                .or(() -> designationRepository.findByCodeIgnoreCase(trimmed))
                .orElseGet(() -> {
                    String code = trimmed.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
                    if (code.length() > 16) code = code.substring(0, 16);
                    code = code + "-" + (100 + RANDOM.nextInt(900));
                    return designationRepository.save(Designation.builder()
                            .code(code)
                            .title(trimmed)
                            .department(department)
                            .levelRank(3)
                            .active(true)
                            .build());
                });
    }

    public String generateUniqueEmployeeCode() {
        for (int i = 0; i < 10; i++) {
            String candidate = "EMP-" + (10000 + RANDOM.nextInt(90000));
            if (!employeeRepository.existsByEmployeeCodeIgnoreCase(candidate)) {
                return candidate;
            }
        }
        return "EMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public EmployeeDto.EmployeeResponse toResponse(Employee emp, boolean maskSensitive) {
        String managerName = null;
        if (emp.getReportingManagerId() != null) {
            managerName = employeeRepository.findById(emp.getReportingManagerId())
                    .map(Employee::getFullName)
                    .orElse(null);
        }

        return EmployeeDto.EmployeeResponse.builder()
                .id(emp.getId())
                .userId(emp.getUserId())
                .employeeCode(emp.getEmployeeCode())
                .firstName(emp.getFirstName())
                .lastName(emp.getLastName())
                .email(emp.getEmail())
                .phone(emp.getPhone())
                .departmentId(emp.getDepartment() != null ? emp.getDepartment().getId() : null)
                .department(emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .designationId(emp.getDesignation() != null ? emp.getDesignation().getId() : null)
                .designation(emp.getDesignation() != null ? emp.getDesignation().getTitle() : null)
                .joiningDate(emp.getJoiningDate())
                .employmentType(emp.getEmploymentType())
                .status(emp.getStatus())
                .reportingManagerId(emp.getReportingManagerId())
                .reportingManagerName(managerName)
                .panNumber(maskSensitive ? MaskingUtil.maskPan(emp.getPanNumber()) : emp.getPanNumber())
                .aadhaarNumber(maskSensitive ? MaskingUtil.maskAadhaar(emp.getAadhaarNumber()) : emp.getAadhaarNumber())
                .bankAccountNumber(maskSensitive ? MaskingUtil.maskAccount(emp.getBankAccountNumber()) : emp.getBankAccountNumber())
                .bankIfsc(emp.getBankIfsc())
                .bankName(emp.getBankName())
                .createdAt(emp.getCreatedAt())
                .updatedAt(emp.getUpdatedAt())
                .build();
    }

    private EmployeeDto.EmployeeDocumentResponse toDocResponse(EmployeeDocument doc) {
        return EmployeeDto.EmployeeDocumentResponse.builder()
                .id(doc.getId())
                .employeeId(doc.getEmployeeId())
                .documentType(doc.getDocumentType())
                .fileName(doc.getFileName())
                .contentType(doc.getContentType())
                .fileSize(doc.getFileSize())
                .verificationStatus(doc.getVerificationStatus())
                .verifiedBy(doc.getVerifiedBy())
                .verifiedAt(doc.getVerifiedAt())
                .remarks(doc.getRemarks())
                .uploadedAt(doc.getUploadedAt())
                .build();
    }

    private void verifySelfOrPrivileged(Employee employee, UserPrincipal principal) {
        boolean isPrivileged = principal.hasAnyRole(
                "SUPER_ADMIN", "HR_ADMIN", "HR_MANAGER", "FINANCE_ADMIN", "FINANCE_MANAGER"
        );
        boolean isSelf = principal.getId().equals(employee.getUserId())
                || principal.getEmail().equalsIgnoreCase(employee.getEmail());
        if (!isPrivileged && !isSelf) {
            throw new ForbiddenOperationException("Access denied to another employee's confidential records.");
        }
    }

    private void recordHistory(String empId, String eventType, String prevVal, String newVal, String remarks, String actor) {
        historyRepository.save(EmployeeHistory.builder()
                .employeeId(empId)
                .eventType(eventType)
                .previousValue(prevVal)
                .newValue(newVal)
                .remarks(remarks)
                .changedBy(actor)
                .build());
    }

    private void validateStatus(String status) {
        if (!VALID_STATUSES.contains(status)) {
            throw new BusinessException("Invalid employment status: " + status + ". Allowed: " + VALID_STATUSES);
        }
    }

    private String blankToNull(String val) {
        return (val != null && !val.isBlank()) ? val.trim() : null;
    }
}
