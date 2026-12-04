package com.company.hcm.payroll.repository;

import com.company.hcm.payroll.entity.PayrollRun;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollRunRepository extends JpaRepository<PayrollRun, String> {
    Optional<PayrollRun> findByPeriod(String period);
    boolean existsByPeriod(String period);
    Page<PayrollRun> findAllByOrderByPeriodDesc(Pageable pageable);
    List<PayrollRun> findAllByOrderByPeriodAsc();
}
