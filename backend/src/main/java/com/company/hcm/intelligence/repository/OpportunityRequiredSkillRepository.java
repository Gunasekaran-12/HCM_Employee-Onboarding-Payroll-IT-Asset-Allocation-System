package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.OpportunityRequiredSkill;
import com.company.hcm.intelligence.entity.OpportunityRequiredSkillId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OpportunityRequiredSkillRepository extends JpaRepository<OpportunityRequiredSkill, OpportunityRequiredSkillId> {
    List<OpportunityRequiredSkill> findByIdOpportunityId(String opportunityId);
}
