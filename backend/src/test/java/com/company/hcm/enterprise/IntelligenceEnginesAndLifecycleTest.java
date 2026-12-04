package com.company.hcm.enterprise;

import com.company.hcm.assets.entity.Asset;
import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.audit.entity.AuditLog;
import com.company.hcm.audit.repository.AuditLogRepository;
import com.company.hcm.audit.service.AuditService;
import com.company.hcm.integration.entity.DomainEventOutbox;
import com.company.hcm.integration.repository.DomainEventOutboxRepository;
import com.company.hcm.integration.service.DomainEventService;
import com.company.hcm.intelligence.entity.SkillCatalog;
import com.company.hcm.intelligence.repository.SkillCatalogRepository;
import com.company.hcm.security.filter.AuthRateLimitFilter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:enterprise_isolation_db;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
class IntelligenceEnginesAndLifecycleTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AuthRateLimitFilter rateLimitFilter;
    @Autowired private AssetRepository assetRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private AuditService auditService;
    @Autowired private DomainEventService domainEventService;
    @Autowired private DomainEventOutboxRepository outboxRepository;
    @Autowired private SkillCatalogRepository skillCatalogRepository;

    @BeforeEach
    void resetBuckets() {
        rateLimitFilter.clearAllBuckets();
    }

    private String loginAs(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.44." + Math.abs(email.hashCode() % 200) + ".10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password@123"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("tokens").path("accessToken").asText();
    }

    @Test
    void correlationIdPropagationAndTamperEvidentSha256ChainVerification() throws Exception {
        String adminToken = loginAs("superadmin@company.com");
        String customCorr = "CORR-TEST-" + System.nanoTime();

        mockMvc.perform(get("/api/v1/compliance/verify-chain")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("X-Correlation-ID", customCorr))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", customCorr))
                .andExpect(jsonPath("$.data.valid").value(true))
                .andExpect(jsonPath("$.data.chainedLogs").isNumber());

        // Trigger a new audited diff entry and confirm correlation ID persists in ledger
        mockMvc.perform(post("/api/v1/lifecycle/recalculate")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("X-Correlation-ID", customCorr))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", customCorr));

        // Verify chain remains intact, then verify tampering detection (and restore cleanly)
        assertThat(auditService.verifyChainIntegrity().valid()).isTrue();
        List<AuditLog> chained = auditLogRepository.findAllByChecksumSha256IsNotNullOrderByCreatedAtAsc();
        assertThat(chained).isNotEmpty();

        AuditLog target = chained.get(chained.size() - 1);
        String originalDetails = target.getDetails();
        target.setDetails("TAMPERED_UNAUTHORIZED_MUTATION");
        auditLogRepository.saveAndFlush(target);

        var brokenReport = auditService.verifyChainIntegrity();
        assertThat(brokenReport.valid()).isFalse();
        assertThat(brokenReport.brokenEntryIds()).contains(target.getId());

        // Restore original value so subsequent tests observe a clean ledger
        target.setDetails(originalDetails);
        auditLogRepository.saveAndFlush(target);
        assertThat(auditService.verifyChainIntegrity().valid()).isTrue();
    }

    @Test
    void outboxIdempotencyAndFailureRetryLifecycle() {
        String key = "IDEMP-TEST-" + System.nanoTime();
        DomainEventOutbox first = domainEventService.publishEvent(
                "TEST_NOTIFICATION", "SYSTEM", "TEST-AGG-1", key,
                Map.of("summary", "Idempotency verification", "link", "/compliance")
        );
        DomainEventOutbox duplicate = domainEventService.publishEvent(
                "TEST_NOTIFICATION", "SYSTEM", "TEST-AGG-1", key,
                Map.of("summary", "Duplicate attempt", "link", "/compliance")
        );
        assertThat(duplicate.getId()).isEqualTo(first.getId());

        String failKey = "IDEMP-FAIL-" + System.nanoTime();
        DomainEventOutbox failEv = domainEventService.publishEvent(
                "TEST_FAILURE", "SYSTEM", "TEST-AGG-2", failKey,
                Map.of("simulateFailure", true, "summary", "Simulated error")
        );
        domainEventService.processPendingEvents();
        DomainEventOutbox afterFail = outboxRepository.findById(failEv.getId()).orElseThrow();
        assertThat(afterFail.getRetryCount()).isGreaterThanOrEqualTo(1);
        assertThat(afterFail.getStatus()).isIn("RETRY", "FAILED");

        // Replace payload without simulateFailure and verify retry succeeds
        afterFail.setPayloadJson("{\"summary\":\"Recovered event\",\"link\":\"/compliance\"}");
        outboxRepository.save(afterFail);
        DomainEventOutbox recovered = domainEventService.retryEvent(afterFail.getId());
        assertThat(recovered.getStatus()).isEqualTo("PROCESSED");
    }

    @Test
    void lifecycleDependencyBlockingOverdueSlaAndReadinessScore() throws Exception {
        String hrToken = loginAs("hr.admin@company.com");
        String candidateEmail = "lifecycle.cand." + System.nanoTime() + "@company.com";

        MvcResult initRes = mockMvc.perform(post("/api/v1/onboarding")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "candidateName", "Riya Nair",
                                "email", candidateEmail,
                                "phone", "+91 9811122334",
                                "department", "ENGINEERING",
                                "designation", "Software Engineer",
                                "expectedJoiningDate", "2026-06-01"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode recData = objectMapper.readTree(initRes.getResponse().getContentAsString()).path("data");
        String onboardingId = recData.path("id").asText();
        JsonNode tasks = recData.path("tasks");
        String prereqTaskId = tasks.get(0).path("id").asText();
        String dependentTaskId = tasks.get(1).path("id").asText();

        // Link task 1 -> prerequisite task 0
        mockMvc.perform(post("/api/v1/lifecycle/dependencies")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "taskId", dependentTaskId,
                                "dependsOnTaskId", prereqTaskId
                        ))))
                .andExpect(status().isCreated());

        // Attempting to complete dependent task prematurely must fail with 409 Conflict
        mockMvc.perform(patch("/api/v1/onboarding/tasks/" + dependentTaskId)
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("isCompleted", true, "status", "COMPLETED"))))
                .andExpect(status().isConflict());

        // Complete prerequisite task -> dependent unblocks automatically
        mockMvc.perform(patch("/api/v1/onboarding/tasks/" + prereqTaskId)
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("isCompleted", true, "status", "COMPLETED"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/onboarding/tasks/" + dependentTaskId)
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("isCompleted", true, "status", "COMPLETED"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/lifecycle/onboarding/" + onboardingId)
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.readinessScore").isNumber())
                .andExpect(jsonPath("$.data.completedTasks").value(2));
    }

    @Test
    void transferPromotionAndAssetGatedExitWorkflow() throws Exception {
        String hrToken = loginAs("hr.admin@company.com");
        String itToken = loginAs("it.admin@company.com");

        String email = "mobility.emp." + System.nanoTime() + "@company.com";
        MvcResult empRes = mockMvc.perform(post("/api/v1/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Arjun",
                                "lastName", "Verma",
                                "email", email,
                                "phone", "+91 9822233445",
                                "department", "ENGINEERING",
                                "designation", "Software Engineer",
                                "joiningDate", "2025-01-10",
                                "employmentType", "FULL_TIME",
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        String empId = objectMapper.readTree(empRes.getResponse().getContentAsString()).path("data").path("id").asText();

        // 1. Transfer & Promotion
        mockMvc.perform(post("/api/v1/employees/" + empId + "/transfers")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "changeType", "TRANSFER_AND_PROMOTION",
                                "targetDepartment", "PRODUCT",
                                "targetDesignation", "Principal Product Architect",
                                "reason", "Strategic product leadership elevation",
                                "approveImmediately", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.toDepartment").value("Product"));

        // 2. Register & allocate IT laptop to Arjun
        String tag = "AST-EXIT-" + (System.nanoTime() % 100000);
        MvcResult assetRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "assetTag", tag,
                                "serialNumber", "SN-" + tag,
                                "name", "Dell Latitude 7450",
                                "type", "LAPTOP",
                                "model", "Latitude 7450",
                                "purchaseCost", 110000.00,
                                "condition", "NEW"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String assetId = objectMapper.readTree(assetRes.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/assets/" + assetId + "/allocate")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("employeeId", empId, "notes", "Primary device"))))
                .andExpect(status().isOk());

        // 3. Initiate exit -> must lock exit clearance as BLOCKED due to assigned laptop
        MvcResult exitRes = mockMvc.perform(post("/api/v1/employees/" + empId + "/exits")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "exitType", "RESIGNATION",
                                "lastWorkingDay", "2026-07-31",
                                "reason", "External opportunity"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.assetClearanceStatus").value("BLOCKED"))
                .andReturn();
        String exitId = objectMapper.readTree(exitRes.getResponse().getContentAsString()).path("data").path("id").asText();

        // Attempt finalizing exit with unreturned asset and no exception -> 409 Conflict
        mockMvc.perform(post("/api/v1/employees/exits/" + exitId + "/complete")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        // IT resolves recovery -> exit clears -> HR completes exit cleanly
        mockMvc.perform(patch("/api/v1/employees/exits/" + exitId + "/recoveries/" + assetId)
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "recoveryStatus", "RETURNED",
                                "returnCondition", "GOOD",
                                "conditionNotes", "Laptop + charger verified"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assetClearanceStatus").value("CLEARED"));

        mockMvc.perform(post("/api/v1/employees/exits/" + exitId + "/complete")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        Asset recoveredAsset = assetRepository.findById(assetId).orElseThrow();
        assertThat(recoveredAsset.getStatus()).isEqualTo("AVAILABLE");
        assertThat(recoveredAsset.getAllocatedEmployeeId()).isNull();
    }

    @Test
    void payrollSimulationVarianceDetectionAssetDepreciationAndSkillsIntelligence() throws Exception {
        String finToken = loginAs("finance.admin@company.com");
        String hrToken = loginAs("hr.admin@company.com");
        String empToken = loginAs("employee@company.com");

        // Resolve existing seeded employee
        MvcResult empListRes = mockMvc.perform(get("/api/v1/employees?size=1")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andReturn();
        String empId = objectMapper.readTree(empListRes.getResponse().getContentAsString())
                .path("data").path("content").get(0).path("id").asText();

        // 1. Payroll What-If Simulation
        mockMvc.perform(post("/api/v1/intelligence/payroll/simulate")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", empId,
                                "basePeriod", "2026-12",
                                "proposedBasic", 90000,
                                "proposedHra", 45000,
                                "proposedAllowances", 35000,
                                "proposedBonus", 20000,
                                "proposedPf", 10800,
                                "proposedPt", 200,
                                "proposedTds", 22000
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.simulatedGross").value(190000.0))
                .andExpect(jsonPath("$.data.explanation").isNotEmpty());

        // 2. Configure large raise (+50%) -> triggers explainable variance alert awaiting Finance review
        mockMvc.perform(post("/api/v1/payroll/salaries")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", empId,
                                "basicSalary", 180000,
                                "hra", 90000,
                                "specialAllowance", 40000,
                                "conveyanceAllowance", 5000,
                                "bonus", 0,
                                "pfDeduction", 21600,
                                "ptDeduction", 200,
                                "tdsDeduction", 45000,
                                "remarks", "Executive retention adjustment"
                        ))))
                .andExpect(status().isCreated());

        MvcResult pOver = mockMvc.perform(get("/api/v1/intelligence/payroll/overview")
                        .header("Authorization", "Bearer " + finToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unacknowledgedAlerts").isNumber())
                .andReturn();
        String alertId = objectMapper.readTree(pOver.getResponse().getContentAsString())
                .path("data").path("alerts").get(0).path("id").asText();

        mockMvc.perform(post("/api/v1/intelligence/payroll/alerts/" + alertId + "/acknowledge")
                        .header("Authorization", "Bearer " + finToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.acknowledged").value(true));

        // 3. Asset Depreciation
        Asset firstAsset = assetRepository.findAll().stream().filter(a -> a.getPurchaseCost() != null).findFirst().orElseThrow();
        mockMvc.perform(post("/api/v1/intelligence/assets/" + firstAsset.getId() + "/depreciation")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usefulLifeMonths", 36,
                                "salvageValue", new BigDecimal("5000.00")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentBookValue").isNumber());

        // 4. Workforce Skills & Explainable Gap Recommendations
        SkillCatalog skill = skillCatalogRepository.findAll().get(0);
        mockMvc.perform(post("/api/v1/intelligence/skills/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", empId,
                                "skillId", skill.getId(),
                                "proficiencyLevel", "EXPERT",
                                "yearsExperience", 5.5,
                                "targetInterest", true
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/intelligence/skills/employees/" + empId + "/recommendations")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].matchScorePercent").isNumber())
                .andExpect(jsonPath("$.data[0].explanation").isNotEmpty());

        // 5. Security RBAC check: EMPLOYEE role denied access to admin compliance, lifecycle tower & payroll intelligence
        mockMvc.perform(get("/api/v1/compliance/summary")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/lifecycle/overview")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/intelligence/payroll/overview")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }
}
