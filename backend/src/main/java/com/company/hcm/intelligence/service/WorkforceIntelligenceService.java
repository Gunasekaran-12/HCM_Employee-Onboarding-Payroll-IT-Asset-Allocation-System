package com.company.hcm.intelligence.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ForbiddenOperationException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.department.entity.Department;
import com.company.hcm.department.repository.DepartmentRepository;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.intelligence.dto.IntelligenceDto;
import com.company.hcm.intelligence.entity.*;
import com.company.hcm.intelligence.repository.*;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkforceIntelligenceService {

    private static final Map<String, Integer> LEVEL_RANK = Map.of(
            "BEGINNER", 1,
            "INTERMEDIATE", 2,
            "ADVANCED", 3,
            "EXPERT", 4
    );

    private final SkillCatalogRepository skillCatalogRepository;
    private final EmployeeSkillRepository employeeSkillRepository;
    private final EmployeeCertificationRepository certificationRepository;
    private final InternalOpportunityRepository opportunityRepository;
    private final OpportunityRequiredSkillRepository oppSkillRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<SkillCatalog> listSkillsCatalog() {
        return skillCatalogRepository.findAllByOrderByCategoryAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<IntelligenceDto.EmployeeSkillItem> getEmployeeSkills(String employeeId, UserPrincipal principal) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));
        verifyReadAccess(emp, principal);

        Map<String, SkillCatalog> catalog = skillCatalogRepository.findAll().stream()
                .collect(Collectors.toMap(SkillCatalog::getId, s -> s));

        return employeeSkillRepository.findByEmployeeId(employeeId).stream()
                .map(es -> {
                    SkillCatalog sc = catalog.get(es.getSkillId());
                    return IntelligenceDto.EmployeeSkillItem.builder()
                            .id(es.getId())
                            .skillId(es.getSkillId())
                            .skillCode(sc != null ? sc.getCode() : null)
                            .skillName(sc != null ? sc.getName() : es.getSkillId())
                            .category(sc != null ? sc.getCategory() : null)
                            .proficiencyLevel(es.getProficiencyLevel())
                            .yearsExperience(es.getYearsExperience())
                            .targetInterest(es.isTargetInterest())
                            .build();
                })
                .toList();
    }

    @Transactional
    public IntelligenceDto.EmployeeSkillItem upsertEmployeeSkill(
            IntelligenceDto.UpsertEmployeeSkillRequest request,
            UserPrincipal actor
    ) {
        Employee emp = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.getEmployeeId()));
        verifyWriteAccess(emp, actor);

        SkillCatalog skill = skillCatalogRepository.findById(request.getSkillId())
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found in catalog: " + request.getSkillId()));

        String level = request.getProficiencyLevel().trim().toUpperCase();
        if (!LEVEL_RANK.containsKey(level)) {
            throw new BusinessException("Proficiency level must be BEGINNER, INTERMEDIATE, ADVANCED, or EXPERT.");
        }

        EmployeeSkill es = employeeSkillRepository.findByEmployeeIdAndSkillId(emp.getId(), skill.getId())
                .orElse(EmployeeSkill.builder()
                        .employeeId(emp.getId())
                        .skillId(skill.getId())
                        .build());
        es.setProficiencyLevel(level);
        es.setYearsExperience(request.getYearsExperience());
        es.setTargetInterest(request.isTargetInterest());
        es.setLastAssessedAt(LocalDateTime.now());

        EmployeeSkill saved = employeeSkillRepository.save(es);
        auditService.record("UPDATE_EMPLOYEE_SKILL", "EMPLOYEE_SKILL", saved.getId(),
                "Recorded " + skill.getName() + " (" + level + ") for " + emp.getEmployeeCode());

        return IntelligenceDto.EmployeeSkillItem.builder()
                .id(saved.getId())
                .skillId(skill.getId())
                .skillCode(skill.getCode())
                .skillName(skill.getName())
                .category(skill.getCategory())
                .proficiencyLevel(saved.getProficiencyLevel())
                .yearsExperience(saved.getYearsExperience())
                .targetInterest(saved.isTargetInterest())
                .build();
    }

    @Transactional(readOnly = true)
    public List<EmployeeCertification> listCertifications(String employeeId, UserPrincipal principal) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));
        verifyReadAccess(emp, principal);
        return certificationRepository.findByEmployeeIdOrderByIssuedDateDesc(employeeId);
    }

    @Transactional
    public EmployeeCertification addCertification(
            IntelligenceDto.AddCertificationRequest request,
            UserPrincipal actor
    ) {
        Employee emp = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.getEmployeeId()));
        verifyWriteAccess(emp, actor);

        EmployeeCertification cert = EmployeeCertification.builder()
                .employeeId(emp.getId())
                .title(request.getTitle().trim())
                .issuingOrg(request.getIssuingOrg().trim())
                .credentialId(request.getCredentialId())
                .issuedDate(request.getIssuedDate())
                .expiryDate(request.getExpiryDate())
                .verified(actor.hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "HR_MANAGER"))
                .build();

        EmployeeCertification saved = certificationRepository.save(cert);
        auditService.record("ADD_CERTIFICATION", "EMPLOYEE_CERTIFICATION", saved.getId(),
                "Added certification '" + saved.getTitle() + "' for " + emp.getEmployeeCode());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<IntelligenceDto.OpportunityMatchRecommendation> recommendOpportunitiesForEmployee(
            String employeeId,
            UserPrincipal principal
    ) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));
        verifyReadAccess(emp, principal);

        return computeRecommendations(emp);
    }

    @Transactional(readOnly = true)
    public IntelligenceDto.WorkforceSkillsOverview getOverview(UserPrincipal principal) {
        List<Employee> employees = employeeRepository.findAll();
        List<EmployeeSkill> allSkills = employeeSkillRepository.findAll();
        Map<String, SkillCatalog> catalogMap = skillCatalogRepository.findAll().stream()
                .collect(Collectors.toMap(SkillCatalog::getId, s -> s));

        Map<String, List<EmployeeSkill>> skillsByEmp = allSkills.stream()
                .collect(Collectors.groupingBy(EmployeeSkill::getEmployeeId));

        Map<String, List<Employee>> byDept = employees.stream()
                .filter(e -> e.getDepartment() != null && !"TERMINATED".equals(e.getStatus()))
                .collect(Collectors.groupingBy(e -> e.getDepartment().getName()));

        List<IntelligenceDto.DepartmentSkillSummary> deptMatrix = new ArrayList<>();
        for (Map.Entry<String, List<Employee>> entry : byDept.entrySet()) {
            String deptName = entry.getKey();
            List<Employee> deptEmps = entry.getValue();
            Map<String, Long> skillFreq = new HashMap<>();
            long totalAssign = 0;

            for (Employee e : deptEmps) {
                for (EmployeeSkill es : skillsByEmp.getOrDefault(e.getId(), List.of())) {
                    totalAssign++;
                    String skName = catalogMap.containsKey(es.getSkillId())
                            ? catalogMap.get(es.getSkillId()).getName()
                            : es.getSkillId();
                    skillFreq.merge(skName, 1L, Long::sum);
                }
            }

            List<String> topSkills = skillFreq.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(4)
                    .map(e -> e.getKey() + " (" + e.getValue() + ")")
                    .toList();

            List<String> gaps = catalogMap.values().stream()
                    .map(SkillCatalog::getName)
                    .filter(name -> !skillFreq.containsKey(name))
                    .limit(3)
                    .toList();

            deptMatrix.add(IntelligenceDto.DepartmentSkillSummary.builder()
                    .department(deptName)
                    .employeeCount(deptEmps.size())
                    .skillAssignments(totalAssign)
                    .topSkills(topSkills)
                    .skillGaps(gaps)
                    .build());
        }

        // Compute advisory recommendations for principal's own employee profile if linked, else first active employee
        Employee focusEmp = employeeRepository.findByUserId(principal.getId())
                .or(() -> employeeRepository.findByEmailIgnoreCase(principal.getEmail()))
                .orElseGet(() -> employees.stream().filter(e -> "ACTIVE".equals(e.getStatus())).findFirst().orElse(null));

        List<IntelligenceDto.OpportunityMatchRecommendation> recs = focusEmp != null
                ? computeRecommendations(focusEmp)
                : List.of();

        return IntelligenceDto.WorkforceSkillsOverview.builder()
                .catalogCount(catalogMap.size())
                .totalSkillAssignments(allSkills.size())
                .totalCertifications(certificationRepository.count())
                .departmentMatrix(deptMatrix)
                .sampleRecommendations(recs)
                .build();
    }

    private List<IntelligenceDto.OpportunityMatchRecommendation> computeRecommendations(Employee emp) {
        Map<String, SkillCatalog> catalog = skillCatalogRepository.findAll().stream()
                .collect(Collectors.toMap(SkillCatalog::getId, s -> s));
        Map<String, EmployeeSkill> empSkills = employeeSkillRepository.findByEmployeeId(emp.getId()).stream()
                .collect(Collectors.toMap(EmployeeSkill::getSkillId, s -> s));
        Map<String, String> deptNames = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getId, Department::getName));

        List<InternalOpportunity> opps = opportunityRepository.findByActiveTrueOrderByCreatedAtDesc();
        List<IntelligenceDto.OpportunityMatchRecommendation> recs = new ArrayList<>();

        for (InternalOpportunity opp : opps) {
            List<OpportunityRequiredSkill> reqs = oppSkillRepository.findByIdOpportunityId(opp.getId());
            if (reqs.isEmpty()) continue;

            List<String> matched = new ArrayList<>();
            List<String> gaps = new ArrayList<>();
            double accumulatedScore = 0.0;

            for (OpportunityRequiredSkill req : reqs) {
                SkillCatalog sc = catalog.get(req.getId().getSkillId());
                String skillName = sc != null ? sc.getName() : req.getId().getSkillId();
                int reqRank = LEVEL_RANK.getOrDefault(req.getRequiredLevel().toUpperCase(), 2);

                EmployeeSkill owned = empSkills.get(req.getId().getSkillId());
                if (owned == null) {
                    gaps.add(skillName + " (Missing -> Target: " + req.getRequiredLevel() + ")");
                } else {
                    int empRank = LEVEL_RANK.getOrDefault(owned.getProficiencyLevel().toUpperCase(), 1);
                    if (empRank >= reqRank) {
                        accumulatedScore += 1.0;
                        matched.add(skillName + " (" + owned.getProficiencyLevel() + ")");
                    } else {
                        accumulatedScore += 0.5;
                        gaps.add(skillName + " (" + owned.getProficiencyLevel() + " -> Upgrade to " + req.getRequiredLevel() + ")");
                    }
                }
            }

            int matchPct = (int) Math.round((accumulatedScore / reqs.size()) * 100.0);
            String explanation = String.format(
                    "Deterministic skill-gap evaluation for %s: matched %d of %d requirements (%d%% fit). "
                            + "Advisory only; internal mobility decisions require manager & HR approval.",
                    emp.getFullName(), matched.size(), reqs.size(), matchPct
            );

            recs.add(IntelligenceDto.OpportunityMatchRecommendation.builder()
                    .opportunityId(opp.getId())
                    .title(opp.getTitle())
                    .targetRole(opp.getTargetRole())
                    .departmentName(deptNames.getOrDefault(opp.getDepartmentId(), opp.getDepartmentId()))
                    .matchScorePercent(matchPct)
                    .matchedSkills(matched)
                    .missingOrGapSkills(gaps)
                    .learningPathSummary(opp.getLearningPathSummary())
                    .explanation(explanation)
                    .build());
        }

        recs.sort(Comparator.comparingInt(IntelligenceDto.OpportunityMatchRecommendation::getMatchScorePercent).reversed());
        return recs;
    }

    private void verifyReadAccess(Employee emp, UserPrincipal principal) {
        boolean privileged = principal.hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "HR_MANAGER", "IT_ADMIN", "FINANCE_ADMIN");
        boolean isSelf = principal.getId().equals(emp.getUserId()) || principal.getEmail().equalsIgnoreCase(emp.getEmail());
        if (!privileged && !isSelf) {
            throw new ForbiddenOperationException("Not authorized to view another employee's skill profile.");
        }
    }

    private void verifyWriteAccess(Employee emp, UserPrincipal principal) {
        boolean privileged = principal.hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "HR_MANAGER");
        boolean isSelf = principal.getId().equals(emp.getUserId()) || principal.getEmail().equalsIgnoreCase(emp.getEmail());
        if (!privileged && !isSelf) {
            throw new ForbiddenOperationException("Not authorized to modify another employee's skill profile.");
        }
    }
}
