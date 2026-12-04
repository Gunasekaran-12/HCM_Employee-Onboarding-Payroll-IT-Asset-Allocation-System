package com.company.hcm.assets.repository;

import com.company.hcm.assets.entity.AssetCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssetCategoryRepository extends JpaRepository<AssetCategory, String> {
    Optional<AssetCategory> findByCodeIgnoreCase(String code);
    Optional<AssetCategory> findByNameIgnoreCase(String name);
    List<AssetCategory> findAllByOrderByNameAsc();
}
