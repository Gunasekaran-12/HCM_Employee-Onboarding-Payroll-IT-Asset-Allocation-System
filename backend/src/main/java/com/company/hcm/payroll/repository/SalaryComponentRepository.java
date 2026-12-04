package com.company.hcm.payroll.repository;

import com.company.hcm.payroll.entity.SalaryComponent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalaryComponentRepository extends JpaRepository<SalaryComponent, String> {
    List<SalaryComponent> findBySalaryStructureId(String salaryStructureId);
}
