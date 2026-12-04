package com.company.hcm.workflows;

import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.security.filter.AuthRateLimitFilter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DomainWorkflowsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private AuthRateLimitFilter rateLimitFilter;

    @BeforeEach
    void resetBuckets() {
        rateLimitFilter.clearAllBuckets();
    }

    private String loginAs(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.30." + Math.abs(email.hashCode() % 200) + ".1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password@123"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("tokens").path("accessToken").asText();
    }

    @Test
    void employeeCrudConflictAndDocumentVerificationWorkflow() throws Exception {
        String hrToken = loginAs("hr.admin@company.com");
        String empEmail = "workflow.emp." + System.nanoTime() + "@company.com";

        Map<String, Object> createPayload = Map.ofEntries(
                Map.entry("firstName", "Neha"),
                Map.entry("lastName", "Kapoor"),
                Map.entry("email", empEmail),
                Map.entry("phone", "+91 9876543210"),
                Map.entry("department", "ENGINEERING"),
                Map.entry("designation", "Senior Software Engineer"),
                Map.entry("joiningDate", "2026-04-01"),
                Map.entry("employmentType", "FULL_TIME"),
                Map.entry("status", "ACTIVE"),
                Map.entry("panNumber", "ABCDE1234F")
        );

        MvcResult created = mockMvc.perform(post("/api/v1/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.department").value("Engineering"))
                .andExpect(jsonPath("$.data.panNumber").value("XXXXXX234F"))
                .andReturn();

        String empId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Duplicate email must fail with 409 Conflict
        mockMvc.perform(post("/api/v1/employees")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createPayload)))
                .andExpect(status().isConflict());

        // Lifecycle status transition
        mockMvc.perform(patch("/api/v1/employees/" + empId + "/status")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROBATION\",\"reason\":\"Initial evaluation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROBATION"));

        // Document upload, verification, and download
        MockMultipartFile pdf = new MockMultipartFile(
                "file", "offer-letter.pdf", "application/pdf",
                "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult uploadedDoc = mockMvc.perform(multipart("/api/v1/employees/" + empId + "/documents")
                        .file(pdf)
                        .param("documentType", "OFFER_LETTER")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.verificationStatus").value("PENDING"))
                .andReturn();

        String docId = objectMapper.readTree(uploadedDoc.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(patch("/api/v1/employees/documents/" + docId + "/verify")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"verificationStatus\":\"VERIFIED\",\"remarks\":\"Validated against HR files\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));

        mockMvc.perform(get("/api/v1/employees/documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk());
    }

    @Test
    void onboardingChecklistAndDuplicateSafeApprovalWorkflow() throws Exception {
        String hrToken = loginAs("hr.admin@company.com");
        String candidateEmail = "candidate." + System.nanoTime() + "@company.com";

        MvcResult initiated = mockMvc.perform(post("/api/v1/onboarding")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "candidateName", "Siddharth Joshi",
                                "email", candidateEmail,
                                "phone", "+91 9988776655",
                                "department", "PRODUCT",
                                "designation", "Lead Product Manager",
                                "expectedJoiningDate", "2026-06-01"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.tasks.length()").value(10))
                .andReturn();

        JsonNode data = objectMapper.readTree(initiated.getResponse().getContentAsString()).path("data");
        String onboardingId = data.path("id").asText();
        String firstTaskId = data.path("tasks").get(0).path("id").asText();

        // Mark a checklist item completed
        mockMvc.perform(patch("/api/v1/onboarding/tasks/" + firstTaskId)
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isCompleted\":true,\"remarks\":\"Verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isCompleted").value(true));

        // Approve onboarding -> creates Employee profile
        MvcResult approved = mockMvc.perform(post("/api/v1/onboarding/" + onboardingId + "/approve")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Cleared all checks\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.employeeId").isNotEmpty())
                .andReturn();

        String createdEmpId = objectMapper.readTree(approved.getResponse().getContentAsString())
                .path("data").path("employeeId").asText();
        assertThat(employeeRepository.findById(createdEmpId)).isPresent();

        // Duplicate approval rejected cleanly
        mockMvc.perform(post("/api/v1/onboarding/" + onboardingId + "/approve")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());
    }

    @Test
    void payrollConfigureProcessApproveImmutabilityAndPdfWorkflow() throws Exception {
        String finToken = loginAs("finance.admin@company.com");
        Employee emp = employeeRepository.findByEmailIgnoreCase("employee@company.com").orElseThrow();

        // Configure salary -> creates active history row
        mockMvc.perform(post("/api/v1/payroll/salaries")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", emp.getId(),
                                "basicSalary", 55000,
                                "hra", 22000,
                                "specialAllowance", 18000,
                                "conveyanceAllowance", 2000,
                                "bonus", 3000,
                                "pfDeduction", 6600,
                                "ptDeduction", 200,
                                "tdsDeduction", 8200
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.grossSalary").value(100000));

        // Initialize draft payroll run for future unique period
        String period = "2029-11";
        MvcResult createdRun = mockMvc.perform(post("/api/v1/payroll/runs")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("period", period, "notes", "Test payroll cycle"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn();

        String runId = objectMapper.readTree(createdRun.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Duplicate payroll cycle prevention
        mockMvc.perform(post("/api/v1/payroll/runs")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("period", period))))
                .andExpect(status().isConflict());

        // Process payroll calculations
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/process")
                        .header("Authorization", "Bearer " + finToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEmployees").isNumber());

        // Approve payroll run
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/approve")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Approved by Finance\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // Immutability check: approved run cannot be re-processed
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/process")
                        .header("Authorization", "Bearer " + finToken))
                .andExpect(status().isConflict());

        // Fetch generated payslip & verify real PDF download
        MvcResult slips = mockMvc.perform(get("/api/v1/payroll/payslips")
                        .param("period", period)
                        .param("employeeId", emp.getId())
                        .header("Authorization", "Bearer " + finToken))
                .andExpect(status().isOk())
                .andReturn();

        String payslipId = objectMapper.readTree(slips.getResponse().getContentAsString())
                .path("data").path("content").get(0).path("id").asText();

        byte[] pdfBytes = mockMvc.perform(get("/api/v1/payroll/payslips/" + payslipId + "/download")
                        .header("Authorization", "Bearer " + finToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn()
                .getResponse().getContentAsByteArray();

        assertThat(new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }

    @Test
    void itAssetRegistrationAllocationConflictReturnDamagedAndMaintenanceWorkflow() throws Exception {
        String itToken = loginAs("it.admin@company.com");
        Employee emp = employeeRepository.findByEmailIgnoreCase("employee@company.com").orElseThrow();
        String uniqueSuffix = String.valueOf(System.nanoTime()).substring(7);

        MvcResult created = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "assetTag", "AST-TST-" + uniqueSuffix,
                                "serialNumber", "SN-TST-" + uniqueSuffix,
                                "name", "MacBook Pro 16 Test",
                                "type", "LAPTOP",
                                "model", "M3 Max 64GB"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"))
                .andReturn();

        String assetId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Allocate to active employee
        mockMvc.perform(post("/api/v1/assets/" + assetId + "/allocate")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", emp.getId(),
                                "notes", "Assigned for engineering work"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ALLOCATED"));

        // Double allocation must fail with 409 Conflict
        mockMvc.perform(post("/api/v1/assets/" + assetId + "/allocate")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", emp.getId(),
                                "notes", "Concurrent second attempt"
                        ))))
                .andExpect(status().isConflict());

        // Return damaged -> marks DAMAGED, then create maintenance ticket -> UNDER_MAINTENANCE
        mockMvc.perform(post("/api/v1/assets/" + assetId + "/return")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "condition", "DAMAGED",
                                "notes", "Screen cracked during transit"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DAMAGED"));

        MvcResult maintCreated = mockMvc.perform(post("/api/v1/assets/" + assetId + "/maintenance")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "issueDescription", "Display replacement",
                                "vendorName", "AppleCare Enterprise",
                                "maintenanceCost", 12500
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andReturn();

        String maintId = objectMapper.readTree(maintCreated.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(patch("/api/v1/assets/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "resolvedCondition", "GOOD",
                                "maintenanceCost", 12500,
                                "notes", "Display replaced by AppleCare"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + itToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"));
    }

    @Test
    void approvalsAndAuditTrailWorkflow() throws Exception {
        String itAdminToken = loginAs("it.admin@company.com");

        MvcResult created = mockMvc.perform(post("/api/v1/approvals")
                        .header("Authorization", "Bearer " + itAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "requestType", "ASSET",
                                "title", "Workstation GPU Upgrade Request",
                                "description", "ML Workstation Hardware"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();

        String approvalId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/approvals/" + approvalId + "/approve")
                        .header("Authorization", "Bearer " + itAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Budget verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/approvals/audit-trail")
                        .header("Authorization", "Bearer " + itAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }
}
