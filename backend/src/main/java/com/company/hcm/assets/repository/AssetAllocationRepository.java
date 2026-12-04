package com.company.hcm.assets.repository;

import com.company.hcm.assets.entity.AssetAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssetAllocationRepository extends JpaRepository<AssetAllocation, String> {
    List<AssetAllocation> findByAssetIdOrderByCreatedAtDesc(String assetId);
    Optional<AssetAllocation> findFirstByAssetIdAndStatusOrderByCreatedAtDesc(String assetId, String status);
}
