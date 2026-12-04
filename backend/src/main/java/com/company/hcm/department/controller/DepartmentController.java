package com.company.hcm.department.controller;

import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.department.repository.DepartmentRepository;
import com.company.hcm.department.repository.DesignationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
@Tag(name = "Departments & Designations", description = "Master organizational department and designation reference endpoints")
public class DepartmentController {

    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;

    @GetMapping
    @Operation(summary = "List active departments")
    public ResponseEntity<ApiResponse<List<DepartmentItem>>> getDepartments() {
        List<DepartmentItem> list = departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(d -> new DepartmentItem(d.getId(), d.getCode(), d.getName(), d.getDescription(), d.getHeadName()))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/designations")
    @Operation(summary = "List active designations optionally filtered by departmentId")
    public ResponseEntity<ApiResponse<List<DesignationItem>>> getDesignations(
            @RequestParam(required = false) String departmentId
    ) {
        var rows = (departmentId != null && !departmentId.isBlank())
                ? designationRepository.findByDepartmentIdAndActiveTrueOrderByTitleAsc(departmentId)
                : designationRepository.findByActiveTrueOrderByTitleAsc();

        List<DesignationItem> list = rows.stream()
                .map(des -> new DesignationItem(
                        des.getId(),
                        des.getCode(),
                        des.getTitle(),
                        des.getDepartment().getId(),
                        des.getDepartment().getName(),
                        des.getLevelRank()))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @Getter
    @AllArgsConstructor
    public static class DepartmentItem {
        private String id;
        private String code;
        private String name;
        private String description;
        private String headName;
    }

    @Getter
    @AllArgsConstructor
    public static class DesignationItem {
        private String id;
        private String code;
        private String title;
        private String departmentId;
        private String departmentName;
        private int levelRank;
    }
}
