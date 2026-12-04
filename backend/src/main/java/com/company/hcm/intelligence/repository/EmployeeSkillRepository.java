package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.EmployeeSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeSkillRepository extends JpaRepository<EmployeeSkill, String> {
    List<EmployeeSkill> findByEmployeeId(String employeeId);
    Optional<EmployeeSkill> findByEmployeeIdAndSkillId(String employeeId, String skillId);
}
