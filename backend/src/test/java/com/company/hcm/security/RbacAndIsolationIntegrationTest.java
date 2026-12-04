package com.company.hcm.security;

import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.security.filter.AuthRateLimitFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RbacAndIsolationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private AuthRateLimitFilter rateLimitFilter;

    @BeforeEach
    void clearRateLimit() {
        rateLimitFilter.clearAllBuckets();
    }

    private String loginAs(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.20." + Math.abs(email.hashCode() % 200) + ".1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Password@123"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("tokens").path("accessToken").asText();
    }

    @Test
    void employeeIsDeniedAdminEmployeesOnboardingPayrollAndApprovalsEndpoints() throws Exception {
        String empToken = loginAs("employee@company.com");

        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/employees").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/onboarding").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/payroll/runs").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/approvals/pending").header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCannotReadAnotherEmployeesRecordOrSalaryHistory() throws Exception {
        String empToken = loginAs("employee@company.com");
        Employee self = employeeRepository.findByEmailIgnoreCase("employee@company.com").orElseThrow();
        Employee other = employeeRepository.findByEmailIgnoreCase("hr.admin@company.com").orElseThrow();

        // Can read own record & own salary history
        mockMvc.perform(get("/api/v1/employees/" + self.getId()).header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("employee@company.com"));

        mockMvc.perform(get("/api/v1/payroll/salaries/" + self.getId() + "/history")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk());

        // Cross-tenant/cross-user access to another employee MUST return 403 Forbidden
        mockMvc.perform(get("/api/v1/employees/" + other.getId()).header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/payroll/salaries/" + other.getId() + "/history")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void hrAndItSupportRespectModuleAndApprovalBoundaries() throws Exception {
        String hrToken = loginAs("hr.admin@company.com");
        String itToken = loginAs("it.support@company.com");
        String finToken = loginAs("finance.admin@company.com");

        // HR cannot initialize payroll runs
        mockMvc.perform(post("/api/v1/payroll/runs")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"period\":\"2028-10\"}"))
                .andExpect(status().isForbidden());

        // IT_SUPPORT cannot create employees or access admin endpoints
        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + itToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@company.com\",\"password\":\"Password@123\",\"firstName\":\"A\",\"lastName\":\"B\",\"roles\":[\"EMPLOYEE\"]}"))
                .andExpect(status().isForbidden());

        // Finance submits PAYROLL approval; HR_ADMIN must NOT be allowed to approve a PAYROLL item
        MvcResult createdApproval = mockMvc.perform(post("/api/v1/approvals")
                        .header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "requestType", "PAYROLL",
                                "title", "Test Finance Signoff",
                                "description", "Role boundary verification"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        String approvalId = objectMapper.readTree(createdApproval.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/approvals/" + approvalId + "/approve")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdminCanProvisionUsersAndManageRoles() throws Exception {
        String adminToken = loginAs("superadmin@company.com");
        String newEmail = "rbac.new." + System.nanoTime() + "@company.com";

        MvcResult created = mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", newEmail,
                                "password", "StrongPass@123",
                                "firstName", "Rbac",
                                "lastName", "Provisioned",
                                "roles", List.of("IT_SUPPORT")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value(newEmail))
                .andReturn();

        String userId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/admin/users/login-history")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());

        mockMvc.perform(put("/api/v1/admin/users/" + userId + "/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"IT_ADMIN\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("IT_ADMIN"));

        mockMvc.perform(post("/api/v1/admin/users/" + userId + "/roles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isMethodNotAllowed());
    }
}
