package com.company.hcm.onboarding.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.department.entity.Department;
import com.company.hcm.department.entity.Designation;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.employee.service.EmployeeService;
import com.company.hcm.lifecycle.service.LifecycleControlTowerService;
import com.company.hcm.notifications.service.NotificationService;
import com.company.hcm.onboarding.dto.OnboardingDto;
import com.company.hcm.onboarding.entity.OnboardingRecord;
import com.company.hcm.onboarding.entity.OnboardingTask;
import com.company.hcm.onboarding.repository.OnboardingRecordRepository;
import com.company.hcm.onboarding.repository.OnboardingTaskRepository;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OnboardingService {

    private final OnboardingRecordRepository recordRepository;
    private final OnboardingTaskRepository taskRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final LifecycleControlTowerService lifecycleControlTowerService;

    @Transactional(readOnly = true)
    public PagedResponse<OnboardingDto.OnboardingRecordResponse> listRecords(String status, Pageable pageable) {
        Page<OnboardingRecord> page = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status))
                ? recordRepository.findByStatus(status.trim().toUpperCase(), pageable)
                : recordRepository.findAll(pageable);

        List<String> ids = page.getContent().stream().map(OnboardingRecord::getId).toList();
        Map<String, List<OnboardingTask>> tasksByRecord = ids.isEmpty()
                ? Collections.emptyMap()
                : taskRepository.findByOnboardingRecordIdIn(ids).stream()
                        .collect(Collectors.groupingBy(t -> t.getOnboardingRecord().getId()));

        return PagedResponse.from(page, rec -> toResponse(rec, tasksByRecord.getOrDefault(rec.getId(), List.of())));
    }

    @Transactional(readOnly = true)
    public OnboardingDto.OnboardingRecordResponse getById(String id) {
        OnboardingRecord record = recordRepository.findByIdWithTasks(id)
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding record not found: " + id));
        return toResponse(record, record.getTasks());
    }

    @Transactional(readOnly = true)
    public List<OnboardingDto.OnboardingTaskResponse> listAllTasks(String onboardingId) {
        List<OnboardingTask> tasks = (onboardingId != null && !onboardingId.isBlank())
                ? taskRepository.findByOnboardingRecordId(onboardingId.trim())
                : taskRepository.findAll();
        return tasks.stream().map(this::toTaskResponse).toList();
    }

    @Transactional
    public OnboardingDto.OnboardingRecordResponse initiate(OnboardingDto.InitiateOnboardingRequest request, UserPrincipal actor) {
        Department dept = employeeService.resolveDepartment(request.getDepartment());
        Designation desig = employeeService.resolveDesignation(request.getDesignation(), dept);

        LocalDate joiningDate = request.getExpectedJoiningDate() != null
                ? request.getExpectedJoiningDate()
                : LocalDate.now().plusDays(14);

        OnboardingRecord record = OnboardingRecord.builder()
                .candidateName(request.getCandidateName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .phone(request.getPhone().trim())
                .department(dept)
                .designation(desig)
                .expectedJoiningDate(joiningDate)
                .status("IN_PROGRESS")
                .progressPercent(0)
                .notes(request.getNotes())
                .tasks(new ArrayList<>())
                .build();

        // Standard 10-step configurable enterprise onboarding workflow
        record.getTasks().add(buildTask(record, "Personal information submission", "Complete personal and emergency contact profile", "HR", "EMPLOYEE", joiningDate.minusDays(7)));
        record.getTasks().add(buildTask(record, "Identity document submission", "Upload PAN and Aadhaar identity documents", "HR", "EMPLOYEE", joiningDate.minusDays(6)));
        record.getTasks().add(buildTask(record, "Education document submission", "Submit academic transcripts and relieving certificates", "HR", "EMPLOYEE", joiningDate.minusDays(5)));
        record.getTasks().add(buildTask(record, "Address verification", "Verify residential proof and background clearance", "HR", "HR", joiningDate.minusDays(4)));
        record.getTasks().add(buildTask(record, "Employment agreement", "Execute signed offer letter and NDA", "HR", "HR", joiningDate.minusDays(3)));
        record.getTasks().add(buildTask(record, "Finance information collection", "Verify bank account, IFSC, and PF declaration", "Finance", "FINANCE", joiningDate.minusDays(2)));
        record.getTasks().add(buildTask(record, "IT asset allocation", "Assign laptop and hardware equipment from inventory", "IT & Infrastructure", "IT", joiningDate.minusDays(1)));
        record.getTasks().add(buildTask(record, "Account activation", "Provision corporate email, SSO, and VPN credentials", "IT & Infrastructure", "IT", joiningDate));
        record.getTasks().add(buildTask(record, "HR approval", "Review checklist completion and issue HR sign-off", "Human Resources", "HR", joiningDate));
        record.getTasks().add(buildTask(record, "Onboarding completion", "Finalize induction and activate personnel profile", "Human Resources", "HR", joiningDate.plusDays(1)));

        OnboardingRecord saved = recordRepository.save(record);
        lifecycleControlTowerService.syncOnboardingPipeline(saved.getId());
        auditService.record("INITIATE_ONBOARDING", "ONBOARDING", saved.getId(),
                "Initiated onboarding workflow for " + saved.getCandidateName() + " (" + dept.getName() + ")");
        notificationService.broadcast("New Candidate Onboarding",
                saved.getCandidateName() + " has started onboarding for " + dept.getName() + ".",
                "INFO", "/onboarding/" + saved.getId());

        return toResponse(saved, saved.getTasks());
    }

    @Transactional
    public OnboardingDto.OnboardingTaskResponse addTask(OnboardingDto.CreateTaskRequest request, UserPrincipal actor) {
        OnboardingRecord record = recordRepository.findById(request.getOnboardingId())
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding record not found."));

        if ("COMPLETED".equals(record.getStatus()) || "REJECTED".equals(record.getStatus())) {
            throw new BusinessException("Cannot add tasks to a finalized onboarding record.");
        }

        OnboardingTask task = buildTask(
                record,
                request.getTitle().trim(),
                request.getDescription(),
                request.getAssignedDepartment() != null ? request.getAssignedDepartment() : "Human Resources",
                request.getOwnerRole() != null ? request.getOwnerRole().trim().toUpperCase() : "HR",
                request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(7)
        );
        OnboardingTask saved = taskRepository.save(task);
        recalculateProgress(record);
        auditService.record("CREATE_ONBOARDING_TASK", "ONBOARDING_TASK", saved.getId(),
                "Added task '" + saved.getTitle() + "' to onboarding " + record.getCandidateName());

        return toTaskResponse(saved);
    }

    @Transactional
    public OnboardingDto.OnboardingTaskResponse updateTask(
            String taskId, OnboardingDto.UpdateTaskRequest request, UserPrincipal actor
    ) {
        OnboardingTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding task not found: " + taskId));

        OnboardingRecord parent = task.getOnboardingRecord();
        if ("COMPLETED".equals(parent.getStatus()) || "REJECTED".equals(parent.getStatus())) {
            throw new BusinessException("Tasks cannot be modified after onboarding has been " + parent.getStatus() + ".");
        }

        boolean nextCompleted = request.getIsCompleted() != null
                ? request.getIsCompleted()
                : "COMPLETED".equalsIgnoreCase(request.getStatus());

        if (nextCompleted) {
            lifecycleControlTowerService.verifyTaskPrerequisitesCompleted(taskId);
        }

        task.setCompleted(nextCompleted);
        task.setStatus(nextCompleted ? "COMPLETED" : (request.getStatus() != null ? request.getStatus().toUpperCase() : "PENDING"));
        task.setCompletedAt(nextCompleted ? LocalDateTime.now() : null);
        task.setCompletedBy(nextCompleted ? actor.getEmail() : null);
        if (nextCompleted) {
            task.setBlocked(false);
            task.setBlockingReason(null);
        }
        if (request.getRemarks() != null || request.getNotes() != null) {
            task.setRemarks(request.getRemarks() != null ? request.getRemarks() : request.getNotes());
        }

        OnboardingTask savedTask = taskRepository.save(task);
        recalculateProgress(parent);
        lifecycleControlTowerService.syncOnboardingPipeline(parent.getId());

        auditService.record("UPDATE_ONBOARDING_TASK", "ONBOARDING_TASK", savedTask.getId(),
                "Task '" + savedTask.getTitle() + "' updated to " + savedTask.getStatus());

        return toTaskResponse(savedTask);
    }

    @Transactional
    public OnboardingDto.OnboardingRecordResponse approveOnboarding(
            String id, OnboardingDto.ApproveOnboardingRequest request, UserPrincipal actor
    ) {
        OnboardingRecord record = recordRepository.findByIdWithTasks(id)
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding record not found: " + id));

        if ("COMPLETED".equals(record.getStatus())) {
            throw new ConflictException("Onboarding record is already approved and completed.");
        }
        if ("REJECTED".equals(record.getStatus())) {
            throw new BusinessException("Cannot approve a rejected onboarding record.");
        }

        // Mark tasks completed upon executive sign-off if requested/pending
        record.setStatus("COMPLETED");
        record.setProgressPercent(100);
        record.setApprovedAt(LocalDateTime.now());
        record.setApprovedBy(actor.getEmail());
        if (request != null && request.getNotes() != null) {
            record.setHrApprovalNotes(request.getNotes());
        }

        if (record.getEmployeeId() == null) {
            Optional<Employee> existingByEmail = employeeRepository.findByEmailIgnoreCase(record.getEmail());
            if (existingByEmail.isPresent()) {
                Employee existing = existingByEmail.get();
                existing.setStatus("ACTIVE");
                employeeRepository.save(existing);
                record.setEmployeeId(existing.getId());
            } else {
                String[] parts = record.getCandidateName().trim().split("\\s+", 2);
                String firstName = parts[0];
                String lastName = parts.length > 1 ? parts[1] : "Employee";

                Employee newEmployee = Employee.builder()
                        .employeeCode(employeeService.generateUniqueEmployeeCode())
                        .firstName(firstName)
                        .lastName(lastName)
                        .email(record.getEmail())
                        .phone(record.getPhone())
                        .department(record.getDepartment())
                        .designation(record.getDesignation())
                        .joiningDate(record.getExpectedJoiningDate() != null ? record.getExpectedJoiningDate() : LocalDate.now())
                        .employmentType("FULL_TIME")
                        .status("ACTIVE")
                        .build();

                Employee savedEmp = employeeRepository.save(newEmployee);
                record.setEmployeeId(savedEmp.getId());
            }
        }

        OnboardingRecord saved = recordRepository.save(record);
        auditService.record("APPROVE_ONBOARDING", "ONBOARDING", saved.getId(),
                "Approved onboarding for " + saved.getCandidateName() + " (Employee ID: " + saved.getEmployeeId() + ")");
        notificationService.broadcast("Onboarding Completed",
                saved.getCandidateName() + " onboarding approved and employee profile activated.",
                "SUCCESS", "/employees/" + saved.getEmployeeId());

        return toResponse(saved, saved.getTasks());
    }

    @Transactional
    public OnboardingDto.OnboardingRecordResponse rejectOnboarding(
            String id, OnboardingDto.ApproveOnboardingRequest request, UserPrincipal actor
    ) {
        OnboardingRecord record = recordRepository.findByIdWithTasks(id)
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding record not found: " + id));

        if ("COMPLETED".equals(record.getStatus())) {
            throw new BusinessException("Cannot reject an already completed onboarding record.");
        }
        if ("REJECTED".equals(record.getStatus())) {
            throw new ConflictException("Onboarding record is already rejected.");
        }

        record.setStatus("REJECTED");
        record.setApprovedBy(actor.getEmail());
        record.setApprovedAt(LocalDateTime.now());
        if (request != null && request.getNotes() != null) {
            record.setHrApprovalNotes(request.getNotes());
        }

        OnboardingRecord saved = recordRepository.save(record);
        auditService.record("REJECT_ONBOARDING", "ONBOARDING", saved.getId(),
                "Rejected onboarding for " + saved.getCandidateName());
        return toResponse(saved, saved.getTasks());
    }

    private void recalculateProgress(OnboardingRecord parent) {
        List<OnboardingTask> tasks = taskRepository.findByOnboardingRecordId(parent.getId());
        long completed = tasks.stream().filter(OnboardingTask::isCompleted).count();
        int percent = tasks.isEmpty() ? 0 : (int) Math.round(((double) completed / tasks.size()) * 100);
        parent.setProgressPercent(percent);

        if (percent == 100 && !"COMPLETED".equals(parent.getStatus())) {
            parent.setStatus("PENDING_APPROVAL");
        } else if (percent > 0 && percent < 100) {
            parent.setStatus("IN_PROGRESS");
        } else if (percent == 0) {
            parent.setStatus("NOT_STARTED");
        }
        recordRepository.save(parent);
    }

    private OnboardingTask buildTask(OnboardingRecord record, String title, String desc, String dept, String role, LocalDate due) {
        return OnboardingTask.builder()
                .onboardingRecord(record)
                .title(title)
                .description(desc)
                .assignedDepartment(dept)
                .ownerRole(role)
                .dueDate(due)
                .slaDueAt(due != null ? due.atTime(18, 0) : null)
                .status("PENDING")
                .isCompleted(false)
                .required(true)
                .build();
    }

    private OnboardingDto.OnboardingRecordResponse toResponse(OnboardingRecord rec, List<OnboardingTask> tasks) {
        return OnboardingDto.OnboardingRecordResponse.builder()
                .id(rec.getId())
                .candidateName(rec.getCandidateName())
                .email(rec.getEmail())
                .phone(rec.getPhone())
                .department(rec.getDepartment() != null ? rec.getDepartment().getName() : null)
                .designation(rec.getDesignation() != null ? rec.getDesignation().getTitle() : null)
                .expectedJoiningDate(rec.getExpectedJoiningDate())
                .status(rec.getStatus())
                .progressPercent(rec.getProgressPercent())
                .notes(rec.getNotes())
                .hrApprovalNotes(rec.getHrApprovalNotes())
                .employeeId(rec.getEmployeeId())
                .approvedBy(rec.getApprovedBy())
                .approvedAt(rec.getApprovedAt())
                .createdAt(rec.getCreatedAt())
                .tasks(tasks.stream().map(this::toTaskResponse).toList())
                .build();
    }

    private OnboardingDto.OnboardingTaskResponse toTaskResponse(OnboardingTask t) {
        return OnboardingDto.OnboardingTaskResponse.builder()
                .id(t.getId())
                .onboardingId(t.getOnboardingRecord() != null ? t.getOnboardingRecord().getId() : null)
                .title(t.getTitle())
                .description(t.getDescription())
                .assignedDepartment(t.getAssignedDepartment())
                .assignedUserId(t.getAssignedUserId())
                .ownerRole(t.getOwnerRole())
                .dueDate(t.getDueDate())
                .status(t.getStatus())
                .isCompleted(t.isCompleted())
                .completedAt(t.getCompletedAt())
                .completedBy(t.getCompletedBy())
                .remarks(t.getRemarks())
                .required(t.isRequired())
                .build();
    }
}
