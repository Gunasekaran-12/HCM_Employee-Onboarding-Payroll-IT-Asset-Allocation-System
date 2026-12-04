package com.company.hcm.payroll.repository;

import com.company.hcm.payroll.entity.EmployeeSalaryHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeSalaryHistoryRepository extends JpaRepository<EmployeeSalaryHistory, String> {
    List<EmployeeSalaryHistory> findByEmployeeIdOrderByEffectiveFromDescCreatedAtDesc(String employeeId);

    @Query("SELECT s FROM EmployeeSalaryHistory s WHERE s.employeeId = :employeeId AND s.effectiveTo IS NULL ORDER BY s.effectiveFrom DESC, s.createdAt DESC")
    List<EmployeeSalaryHistory> findActiveByEmployeeId(@Param("employeeId") String employeeId);

    default Optional<EmployeeSalaryHistory> findCurrentSalary(String employeeId) {
        return findActiveByEmployeeId(employeeId).stream().findFirst();
    }
}
