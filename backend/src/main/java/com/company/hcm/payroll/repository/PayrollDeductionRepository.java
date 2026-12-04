package com.company.hcm.payroll.repository;

import com.company.hcm.payroll.entity.PayrollDeduction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PayrollDeductionRepository extends JpaRepository<PayrollDeduction, String> {
    List<PayrollDeduction> findByPayslipId(String payslipId);
}
