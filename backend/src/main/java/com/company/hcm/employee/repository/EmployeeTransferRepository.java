package com.company.hcm.employee.repository;

import com.company.hcm.employee.entity.EmployeeTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeTransferRepository extends JpaRepository<EmployeeTransfer, String> {
    List<EmployeeTransfer> findByEmployeeIdOrderByCreatedAtDesc(String employeeId);
    List<EmployeeTransfer> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
