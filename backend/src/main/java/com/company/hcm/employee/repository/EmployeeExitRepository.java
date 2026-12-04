package com.company.hcm.employee.repository;

import com.company.hcm.employee.entity.EmployeeExit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeExitRepository extends JpaRepository<EmployeeExit, String> {
    List<EmployeeExit> findByEmployeeIdOrderByCreatedAtDesc(String employeeId);
    List<EmployeeExit> findAllByOrderByCreatedAtDesc();
    long countByStatusIn(List<String> statuses);
    long countByAssetClearanceStatus(String assetClearanceStatus);
}
