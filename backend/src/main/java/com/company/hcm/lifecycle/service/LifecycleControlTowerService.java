package com.company.hcm.lifecycle.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.employee.repository.EmployeeExitRepository;
import com.company.hcm.employee.repository.EmployeeTransferRepository;
import com.company.hcm.integration.service.DomainEventService;
import com.company.hcm.lifecycle.dto.LifecycleDto;
import com.company.hcm.lifecycle.entity.LifecycleStage;
import com.company.hcm.lifecycle.entity.LifecycleTaskDependency;
import com.company.hcm.lifecycle.repository.LifecycleStageRepository;
import com.company.hcm.lifecycle.repository.LifecycleTaskDependencyRepository;
import com.company.hcm.onboarding.entity.OnboardingRecord;
import com.company.hcm.onboarding.entity.OnboardingTask;
import com.company.hcm.onboarding.repository.OnboardingRecordRepository;
import com.company.hcm.onboarding.repository.OnboardingTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LifecycleControlTowerService {

    private final OnboardingRecordRepository onboardingRecordRepository;
    private final OnboardingTaskRepository onboardingTaskRepository;
    private final LifecycleStageRepository lifecycleStageRepository;
    private final LifecycleTaskDependencyRepository dependencyRepository;
    private final EmployeeTransferRepository transferRepository;
    private final EmployeeExitRepository exitRepository;
    private final AuditService auditService;
    private final DomainEventService domainEventService;

    @Transactional(readOnly = true)
    public LifecycleDto.LifecycleOverviewResponse getOverview() {
        List<OnboardingRecord> records = onboardingRecordRepository.findAll();
        List<LifecycleDto.OnboardingPipelineCard> cards = records.stream()
                .map(this::buildPipelineCard)
                .sorted(Comparator.comparingInt(LifecycleDto.OnboardingPipelineCard::getReadinessScore))
                .toList();

        int avgScore = cards.isEmpty()
                ? 100
                : (int) Math.round(cards.stream().mapToInt(LifecycleDto.OnboardingPipelineCard::getReadinessScore).average().orElse(100));

        long activePipelines = cards.stream()
                .filter(c -> !"COMPLETED".equals(c.getStatus()) && !"REJECTED".equals(c.getStatus()))
                .count();
        long overdueCount = cards.stream().mapToLong(LifecycleDto.OnboardingPipelineCard::getOverdueTasks).sum();
        long blockedCount = cards.stream().mapToLong(LifecycleDto.OnboardingPipelineCard::getBlockedTasks).sum();

        Map<String, long[]> deptCounters = new LinkedHashMap<>();
        for (LifecycleDto.OnboardingPipelineCard card : cards) {
            for (LifecycleDto.PipelineTaskStatus task : card.getTasks()) {
                if (task.isCompleted()) continue;
                String dept = task.getAssignedDepartment() != null ? task.getAssignedDepartment() : "Unassigned";
                long[] counts = deptCounters.computeIfAbsent(dept, k -> new long[3]);
                counts[0]++;
                if (task.isBlocked()) counts[1]++;
                if (task.isOverdueSla()) counts[2]++;
            }
        }

        List<LifecycleDto.DepartmentBlockerSummary> deptSummaries = deptCounters.entrySet().stream()
                .map(e -> LifecycleDto.DepartmentBlockerSummary.builder()
                        .department(e.getKey())
                        .pendingTasks(e.getValue()[0])
                        .blockedTasks(e.getValue()[1])
                        .overdueTasks(e.getValue()[2])
                        .build())
                .sorted(Comparator.comparingLong((LifecycleDto.DepartmentBlockerSummary d) -> d.getBlockedTasks() + d.getOverdueTasks()).reversed())
                .toList();

        return LifecycleDto.LifecycleOverviewResponse.builder()
                .averageReadinessScore(avgScore)
                .activePipelines(activePipelines)
                .overdueSlaCount(overdueCount)
                .blockedTasksCount(blockedCount)
                .pendingTransfersCount(transferRepository.countByStatus("PENDING"))
                .blockedExitsCount(exitRepository.countByAssetClearanceStatus("BLOCKED"))
                .blockingDepartments(deptSummaries)
                .pipelines(cards)
                .build();
    }

    @Transactional(readOnly = true)
    public LifecycleDto.OnboardingPipelineCard getPipelineDetail(String onboardingId) {
        OnboardingRecord record = onboardingRecordRepository.findByIdWithTasks(onboardingId)
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding record not found: " + onboardingId));
        return buildPipelineCard(record);
    }

    @Transactional
    public LifecycleTaskDependency addDependency(LifecycleDto.AddDependencyRequest request) {
        String taskId = request.getTaskId().trim();
        String depId = request.getDependsOnTaskId().trim();
        if (taskId.equals(depId)) {
            throw new BusinessException("A task cannot depend on itself.");
        }

        OnboardingTask task = onboardingTaskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Dependent task not found: " + taskId));
        OnboardingTask prerequisite = onboardingTaskRepository.findById(depId)
                .orElseThrow(() -> new ResourceNotFoundException("Prerequisite task not found: " + depId));

        if (!task.getOnboardingRecord().getId().equals(prerequisite.getOnboardingRecord().getId())) {
            throw new BusinessException("Dependencies must belong to the same onboarding workflow.");
        }
        if (dependencyRepository.existsByTaskIdAndDependsOnTaskId(taskId, depId)) {
            throw new ConflictException("Dependency already exists between these tasks.");
        }
        // Check inverse direct cycle
        if (dependencyRepository.existsByTaskIdAndDependsOnTaskId(depId, taskId)) {
            throw new ConflictException("Cyclic task dependency is not permitted.");
        }

        LifecycleTaskDependency saved = dependencyRepository.save(LifecycleTaskDependency.builder()
                .taskId(taskId)
                .dependsOnTaskId(depId)
                .build());

        syncOnboardingPipeline(task.getOnboardingRecord().getId());
        auditService.record("ADD_LIFECYCLE_DEPENDENCY", "ONBOARDING_TASK", taskId,
                "Linked task '" + task.getTitle() + "' to prerequisite '" + prerequisite.getTitle() + "'");
        return saved;
    }

    @Transactional
    public OnboardingTask updateTaskBlockStatus(String taskId, LifecycleDto.UpdateTaskBlockRequest request) {
        OnboardingTask task = onboardingTaskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Onboarding task not found: " + taskId));

        task.setBlocked(request.isBlocked());
        task.setBlockingReason(request.isBlocked() ? request.getBlockingReason() : null);
        OnboardingTask saved = onboardingTaskRepository.save(task);

        syncOnboardingPipeline(task.getOnboardingRecord().getId());

        if (request.isBlocked()) {
            domainEventService.publishEvent(
                    "TASK_BLOCKED",
                    "ONBOARDING_TASK",
                    saved.getId(),
                    "TASK-BLOCKED-" + saved.getId() + "-" + System.currentTimeMillis(),
                    Map.of(
                            "taskId", saved.getId(),
                            "department", saved.getAssignedDepartment(),
                            "reason", Objects.toString(saved.getBlockingReason(), "Blocked by operations"),
                            "summary", "Onboarding task '" + saved.getTitle() + "' blocked (" + saved.getAssignedDepartment() + ")",
                            "link", "/lifecycle-control-tower"
                    )
            );
        }

        auditService.recordWithDiff(
                "UPDATE_TASK_BLOCKER", "ONBOARDING_TASK", saved.getId(),
                String.valueOf(!request.isBlocked()), String.valueOf(request.isBlocked()),
                request.getBlockingReason(),
                "Updated blocker state for task '" + saved.getTitle() + "'"
        );
        return saved;
    }

    @Transactional
    public void verifyTaskPrerequisitesCompleted(String taskId) {
        List<LifecycleTaskDependency> deps = dependencyRepository.findByTaskId(taskId);
        if (deps.isEmpty()) return;

        List<String> blockingTitles = new ArrayList<>();
        for (LifecycleTaskDependency dep : deps) {
            onboardingTaskRepository.findById(dep.getDependsOnTaskId()).ifPresent(prereq -> {
                if (!prereq.isCompleted()) {
                    blockingTitles.add(prereq.getTitle());
                }
            });
        }
        if (!blockingTitles.isEmpty()) {
            throw new ConflictException("Task cannot be completed until prerequisite task(s) finish: "
                    + String.join(", ", blockingTitles));
        }
    }

    @Transactional
    public void syncOnboardingPipeline(String onboardingId) {
        OnboardingRecord record = onboardingRecordRepository.findByIdWithTasks(onboardingId).orElse(null);
        if (record == null) return;

        List<OnboardingTask> tasks = onboardingTaskRepository.findByOnboardingRecordId(onboardingId);
        Map<String, OnboardingTask> taskMap = tasks.stream().collect(Collectors.toMap(OnboardingTask::getId, t -> t));
        List<String> taskIds = tasks.stream().map(OnboardingTask::getId).toList();
        List<LifecycleTaskDependency> deps = taskIds.isEmpty() ? List.of() : dependencyRepository.findByTaskIdIn(taskIds);
        Map<String, List<String>> depByTask = deps.stream()
                .collect(Collectors.groupingBy(LifecycleTaskDependency::getTaskId,
                        Collectors.mapping(LifecycleTaskDependency::getDependsOnTaskId, Collectors.toList())));

        for (OnboardingTask t : tasks) {
            if (t.isCompleted()) {
                if (t.isBlocked()) {
                    t.setBlocked(false);
                    t.setBlockingReason(null);
                    onboardingTaskRepository.save(t);
                }
                continue;
            }
            List<String> prereqs = depByTask.getOrDefault(t.getId(), List.of());
            List<String> incompletePrereqs = prereqs.stream()
                    .map(taskMap::get)
                    .filter(Objects::nonNull)
                    .filter(p -> !p.isCompleted())
                    .map(OnboardingTask::getTitle)
                    .toList();

            if (!incompletePrereqs.isEmpty()) {
                t.setBlocked(true);
                t.setBlockingReason("Waiting on prerequisite: " + String.join(", ", incompletePrereqs));
                onboardingTaskRepository.save(t);
            } else if (t.isBlocked() && t.getBlockingReason() != null && t.getBlockingReason().startsWith("Waiting on prerequisite:")) {
                t.setBlocked(false);
                t.setBlockingReason(null);
                onboardingTaskRepository.save(t);
            }
        }

        LifecycleDto.OnboardingPipelineCard card = buildPipelineCard(record);
        LifecycleStage stage = lifecycleStageRepository.findFirstByOnboardingIdOrderByUpdatedAtDesc(onboardingId)
                .orElse(LifecycleStage.builder()
                        .onboardingId(onboardingId)
                        .employeeId(record.getEmployeeId())
                        .stageCode("COMPLETED".equals(record.getStatus()) ? "ACTIVE_SERVICE" : "ONBOARDING")
                        .build());

        stage.setEmployeeId(record.getEmployeeId());
        stage.setStageCode("COMPLETED".equals(record.getStatus()) ? "ACTIVE_SERVICE" : "ONBOARDING");
        stage.setStageStatus("COMPLETED".equals(record.getStatus()) ? "COMPLETED"
                : (card.getBlockedTasks() > 0 ? "BLOCKED" : "IN_PROGRESS"));
        stage.setReadinessScore(card.getReadinessScore());
        stage.setBlockingDepartment(card.getPrimaryBlockingDepartment());
        stage.setBlockingReason(card.getBlockingSummary());
        if ("COMPLETED".equals(record.getStatus()) && stage.getCompletedAt() == null) {
            stage.setCompletedAt(LocalDateTime.now());
        }
        lifecycleStageRepository.save(stage);
    }

    @Transactional
    public int recalculateAllPipelines() {
        List<OnboardingRecord> all = onboardingRecordRepository.findAll();
        for (OnboardingRecord rec : all) {
            syncOnboardingPipeline(rec.getId());
        }
        return all.size();
    }

    private LifecycleDto.OnboardingPipelineCard buildPipelineCard(OnboardingRecord record) {
        List<OnboardingTask> tasks = onboardingTaskRepository.findByOnboardingRecordId(record.getId());
        List<String> taskIds = tasks.stream().map(OnboardingTask::getId).toList();
        Map<String, List<String>> depByTask = taskIds.isEmpty()
                ? Collections.emptyMap()
                : dependencyRepository.findByTaskIdIn(taskIds).stream()
                        .collect(Collectors.groupingBy(LifecycleTaskDependency::getTaskId,
                                Collectors.mapping(LifecycleTaskDependency::getDependsOnTaskId, Collectors.toList())));

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        long completedCount = 0;
        long overdueCount = 0;
        long blockedCount = 0;
        Map<String, Long> blockingDeptWeight = new HashMap<>();

        List<LifecycleDto.PipelineTaskStatus> taskStatuses = new ArrayList<>();
        for (OnboardingTask t : tasks) {
            boolean overdue = !t.isCompleted() && ((t.getSlaDueAt() != null && t.getSlaDueAt().isBefore(now))
                    || (t.getDueDate() != null && t.getDueDate().isBefore(today)));
            if (t.isCompleted()) completedCount++;
            if (overdue) overdueCount++;
            if (t.isBlocked() && !t.isCompleted()) blockedCount++;

            if (!t.isCompleted() && (t.isBlocked() || overdue)) {
                String dept = t.getAssignedDepartment() != null ? t.getAssignedDepartment() : "HR";
                blockingDeptWeight.merge(dept, t.isBlocked() ? 2L : 1L, Long::sum);
            }

            taskStatuses.add(LifecycleDto.PipelineTaskStatus.builder()
                    .taskId(t.getId())
                    .title(t.getTitle())
                    .assignedDepartment(t.getAssignedDepartment())
                    .ownerRole(t.getOwnerRole())
                    .status(t.getStatus())
                    .completed(t.isCompleted())
                    .dueDate(t.getDueDate())
                    .slaDueAt(t.getSlaDueAt())
                    .overdueSla(overdue)
                    .blocked(t.isBlocked())
                    .blockingReason(t.getBlockingReason())
                    .dependsOnTaskIds(depByTask.getOrDefault(t.getId(), List.of()))
                    .build());
        }

        int total = tasks.size();
        int readinessScore = computeReadinessScore(record.getStatus(), total, completedCount, overdueCount, blockedCount);

        String primaryBlockingDept = blockingDeptWeight.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);

        String blockingSummary = null;
        if (blockedCount > 0 || overdueCount > 0) {
            blockingSummary = blockedCount + " blocked, " + overdueCount + " overdue SLA task(s)"
                    + (primaryBlockingDept != null ? " (primary bottleneck: " + primaryBlockingDept + ")" : "");
        }

        return LifecycleDto.OnboardingPipelineCard.builder()
                .onboardingId(record.getId())
                .candidateName(record.getCandidateName())
                .department(record.getDepartment() != null ? record.getDepartment().getName() : null)
                .designation(record.getDesignation() != null ? record.getDesignation().getTitle() : null)
                .status(record.getStatus())
                .expectedJoiningDate(record.getExpectedJoiningDate())
                .progressPercent(record.getProgressPercent())
                .readinessScore(readinessScore)
                .totalTasks(total)
                .completedTasks(completedCount)
                .overdueTasks(overdueCount)
                .blockedTasks(blockedCount)
                .primaryBlockingDepartment(primaryBlockingDept)
                .blockingSummary(blockingSummary)
                .tasks(taskStatuses)
                .build();
    }

    public int computeReadinessScore(String status, int totalTasks, long completedTasks, long overdueTasks, long blockedTasks) {
        if ("COMPLETED".equals(status)) return 100;
        if ("REJECTED".equals(status)) return 0;
        if (totalTasks == 0) return 50;

        double completionRatio = (double) completedTasks / totalTasks;
        double baseScore = completionRatio * 80.0 + 20.0;
        double overduePenalty = Math.min(35.0, overdueTasks * 8.0);
        double blockedPenalty = Math.min(35.0, blockedTasks * 10.0);
        int score = (int) Math.round(baseScore - overduePenalty - blockedPenalty);
        return Math.max(0, Math.min(100, score));
    }
}
