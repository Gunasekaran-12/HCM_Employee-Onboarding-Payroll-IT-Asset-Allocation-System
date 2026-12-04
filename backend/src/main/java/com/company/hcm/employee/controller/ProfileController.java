package com.company.hcm.employee.controller;

import com.company.hcm.assets.dto.AssetDto;
import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.assets.service.AssetService;
import com.company.hcm.auth.entity.Role;
import com.company.hcm.auth.entity.User;
import com.company.hcm.auth.repository.UserRepository;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@Tag(name = "Self-Service Profile", description = "Authenticated employee profile and assigned hardware")
public class ProfileController {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final AssetRepository assetRepository;
    private final AssetService assetService;

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Retrieve authenticated user's profile and assigned IT assets")
    public ResponseEntity<ApiResponse<ProfileResponse>> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        User user = userRepository.findByEmailWithRoles(principal.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found."));

        Optional<Employee> empOpt = employeeRepository.findByUserId(user.getId())
                .or(() -> employeeRepository.findByEmailIgnoreCase(user.getEmail()));

        List<AssetDto.AssetResponse> allocatedAssets = empOpt
                .map(emp -> assetRepository.findByAllocatedEmployeeId(emp.getId()).stream()
                        .map(a -> assetService.toResponse(a, false))
                        .toList())
                .orElse(Collections.emptyList());

        String managerName = empOpt.map(Employee::getReportingManagerId)
                .flatMap(employeeRepository::findById)
                .map(Employee::getFullName)
                .orElse("Executive Leadership");

        List<String> roles = user.getRoles().stream().map(Role::getName).sorted().toList();

        ProfileResponse dto = ProfileResponse.builder()
                .id(user.getId())
                .employeeId(empOpt.map(Employee::getId).orElse(null))
                .employeeCode(empOpt.map(Employee::getEmployeeCode).orElse(null))
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(roles.isEmpty() ? "EMPLOYEE" : roles.get(0))
                .roles(roles)
                .phone(user.getPhone() != null ? user.getPhone() : empOpt.map(Employee::getPhone).orElse(null))
                .department(empOpt.map(e -> e.getDepartment().getName()).orElse("Corporate"))
                .designation(empOpt.map(e -> e.getDesignation().getTitle()).orElse(roles.isEmpty() ? "Staff" : roles.get(0)))
                .joiningDate(empOpt.map(Employee::getJoiningDate).orElse(null))
                .employmentType(empOpt.map(Employee::getEmploymentType).orElse("FULL_TIME"))
                .status(empOpt.map(Employee::getStatus).orElse("ACTIVE"))
                .reportingManagerName(managerName)
                .allocatedAssets(allocatedAssets)
                .build();

        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PutMapping
    @Transactional
    @Operation(summary = "Update authenticated user's contact phone or display name")
    public ResponseEntity<ApiResponse<ProfileResponse>> updateProfile(
            @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (request.getFirstName() != null && !request.getFirstName().isBlank()) user.setFirstName(request.getFirstName().trim());
        if (request.getLastName() != null && !request.getLastName().isBlank()) user.setLastName(request.getLastName().trim());
        if (request.getPhone() != null && !request.getPhone().isBlank()) user.setPhone(request.getPhone().trim());
        userRepository.save(user);

        employeeRepository.findByUserId(user.getId())
                .or(() -> employeeRepository.findByEmailIgnoreCase(user.getEmail()))
                .ifPresent(emp -> {
                    if (request.getFirstName() != null && !request.getFirstName().isBlank()) emp.setFirstName(request.getFirstName().trim());
                    if (request.getLastName() != null && !request.getLastName().isBlank()) emp.setLastName(request.getLastName().trim());
                    if (request.getPhone() != null && !request.getPhone().isBlank()) emp.setPhone(request.getPhone().trim());
                    employeeRepository.save(emp);
                });

        return getProfile(principal);
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateProfileRequest {
        private String firstName;
        private String lastName;
        private String phone;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProfileResponse {
        private String id;
        private String employeeId;
        private String employeeCode;
        private String email;
        private String firstName;
        private String lastName;
        private String role;
        private List<String> roles;
        private String phone;
        private String department;
        private String designation;
        private LocalDate joiningDate;
        private String employmentType;
        private String status;
        private String reportingManagerName;
        private List<AssetDto.AssetResponse> allocatedAssets;
    }
}
