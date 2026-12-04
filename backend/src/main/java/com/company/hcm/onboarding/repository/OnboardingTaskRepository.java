package com.company.hcm.onboarding.repository;

import com.company.hcm.onboarding.entity.OnboardingTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OnboardingTaskRepository extends JpaRepository<OnboardingTask, String> {
    List<OnboardingTask> findByOnboardingRecordId(String onboardingRecordId);
    List<OnboardingTask> findByOnboardingRecordIdIn(List<String> onboardingRecordIds);
}
