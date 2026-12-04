package com.company.hcm.lifecycle.repository;

import com.company.hcm.lifecycle.entity.LifecycleStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LifecycleStageRepository extends JpaRepository<LifecycleStage, String> {
    List<LifecycleStage> findAllByOrderByUpdatedAtDesc();
    Optional<LifecycleStage> findFirstByOnboardingIdOrderByUpdatedAtDesc(String onboardingId);
    Optional<LifecycleStage> findFirstByEmployeeIdOrderByUpdatedAtDesc(String employeeId);
}
