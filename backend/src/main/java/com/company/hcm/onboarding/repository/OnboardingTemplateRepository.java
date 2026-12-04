package com.company.hcm.onboarding.repository;

import com.company.hcm.onboarding.entity.OnboardingTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OnboardingTemplateRepository extends JpaRepository<OnboardingTemplate, String> {
}
