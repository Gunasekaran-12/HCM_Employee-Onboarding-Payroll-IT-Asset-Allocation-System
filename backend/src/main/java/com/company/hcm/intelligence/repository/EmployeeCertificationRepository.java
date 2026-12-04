package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.EmployeeCertification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeCertificationRepository extends JpaRepository<EmployeeCertification, String> {
    List<EmployeeCertification> findByEmployeeIdOrderByIssuedDateDesc(String employeeId);
}
