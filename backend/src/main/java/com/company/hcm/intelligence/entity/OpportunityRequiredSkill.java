package com.company.hcm.intelligence.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "opportunity_required_skills")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpportunityRequiredSkill {

    @EmbeddedId
    private OpportunityRequiredSkillId id;

    @Column(nullable = false, length = 20)
    private String requiredLevel; // BEGINNER, INTERMEDIATE, ADVANCED, EXPERT
}
