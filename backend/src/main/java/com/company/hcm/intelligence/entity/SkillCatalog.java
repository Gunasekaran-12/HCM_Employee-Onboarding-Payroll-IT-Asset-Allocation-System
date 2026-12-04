package com.company.hcm.intelligence.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "skills_catalog")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillCatalog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(length = 500)
    private String description;
}
