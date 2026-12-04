package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.SkillCatalog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SkillCatalogRepository extends JpaRepository<SkillCatalog, String> {
    List<SkillCatalog> findAllByOrderByCategoryAscNameAsc();
    Optional<SkillCatalog> findByCodeIgnoreCase(String code);
}
