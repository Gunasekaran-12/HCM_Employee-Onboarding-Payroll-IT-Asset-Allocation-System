package com.company.hcm.onboarding.repository;

import com.company.hcm.onboarding.entity.OnboardingRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OnboardingRecordRepository extends JpaRepository<OnboardingRecord, String> {

    @EntityGraph(attributePaths = {"department", "designation", "tasks"})
    @Query("SELECT r FROM OnboardingRecord r WHERE r.id = :id")
    Optional<OnboardingRecord> findByIdWithTasks(@Param("id") String id);

    @EntityGraph(attributePaths = {"department", "designation"})
    Page<OnboardingRecord> findByStatus(String status, Pageable pageable);

    @EntityGraph(attributePaths = {"department", "designation"})
    Page<OnboardingRecord> findAll(Pageable pageable);

    long countByStatus(String status);
}
