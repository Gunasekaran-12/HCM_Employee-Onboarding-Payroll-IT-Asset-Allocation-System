package com.company.hcm.payroll.repository;

import com.company.hcm.payroll.entity.SalaryStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, String> {
    Optional<SalaryStructure> findByCodeIgnoreCase(String code);
    List<SalaryStructure> findByActiveTrueOrderByNameAsc();
    Optional<SalaryStructure> findFirstByDepartmentIdAndActiveTrue(String departmentId);
}
