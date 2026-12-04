package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.PayrollSimulation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PayrollSimulationRepository extends JpaRepository<PayrollSimulation, String> {
    List<PayrollSimulation> findAllByOrderByCreatedAtDesc();
    List<PayrollSimulation> findByEmployeeIdOrderByCreatedAtDesc(String employeeId);
}
