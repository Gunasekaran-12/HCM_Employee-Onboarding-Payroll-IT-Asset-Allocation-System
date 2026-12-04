package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.InternalOpportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InternalOpportunityRepository extends JpaRepository<InternalOpportunity, String> {
    List<InternalOpportunity> findByActiveTrueOrderByCreatedAtDesc();
}
