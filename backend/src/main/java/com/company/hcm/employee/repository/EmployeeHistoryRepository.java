package com.company.hcm.employee.repository;

import com.company.hcm.employee.entity.EmployeeHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeHistoryRepository extends JpaRepository<EmployeeHistory, String> {
    List<EmployeeHistory> findByEmployeeIdOrderByChangedAtDesc(String employeeId);
}
