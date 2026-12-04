package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.PayrollVarianceAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PayrollVarianceAlertRepository extends JpaRepository<PayrollVarianceAlert, String> {
    List<PayrollVarianceAlert> findAllByOrderByCreatedAtDesc();
    List<PayrollVarianceAlert> findByAcknowledgedFalseOrderByCreatedAtDesc();
    List<PayrollVarianceAlert> findByEmployeeIdOrderByCreatedAtDesc(String employeeId);
    long countByAcknowledgedFalse();
}
