package com.company.hcm.employee.repository;

import com.company.hcm.employee.entity.EmployeeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, String> {
    List<EmployeeDocument> findByEmployeeIdOrderByUploadedAtDesc(String employeeId);
}
