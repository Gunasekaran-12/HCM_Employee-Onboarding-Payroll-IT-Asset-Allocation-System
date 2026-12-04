package com.company.hcm.payroll.repository;

import com.company.hcm.payroll.entity.Payslip;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PayslipRepository extends JpaRepository<Payslip, String> {
    Page<Payslip> findByEmployeeIdOrderByPeriodDesc(String employeeId, Pageable pageable);
    Page<Payslip> findByPeriodOrderByEmployeeNameAsc(String period, Pageable pageable);
    Page<Payslip> findByEmployeeIdAndPeriodOrderByPeriodDesc(String employeeId, String period, Pageable pageable);
    Page<Payslip> findAllByOrderByPeriodDescEmployeeNameAsc(Pageable pageable);
    List<Payslip> findByPayrollRunId(String payrollRunId);
    boolean existsByEmployeeIdAndPeriod(String employeeId, String period);
}
