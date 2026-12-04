package com.company.hcm.payroll.repository;

import com.company.hcm.payroll.entity.PayrollEarning;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PayrollEarningRepository extends JpaRepository<PayrollEarning, String> {
    List<PayrollEarning> findByPayslipId(String payslipId);
}
