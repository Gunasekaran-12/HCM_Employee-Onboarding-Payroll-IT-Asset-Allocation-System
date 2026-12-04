package com.company.hcm.intelligence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class OpportunityRequiredSkillId implements Serializable {

    @Column(name = "opportunity_id", length = 36)
    private String opportunityId;

    @Column(name = "skill_id", length = 36)
    private String skillId;
}
