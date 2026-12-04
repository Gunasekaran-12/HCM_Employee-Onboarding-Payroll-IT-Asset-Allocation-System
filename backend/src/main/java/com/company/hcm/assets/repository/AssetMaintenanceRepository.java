package com.company.hcm.assets.repository;

import com.company.hcm.assets.entity.AssetMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssetMaintenanceRepository extends JpaRepository<AssetMaintenance, String> {
    List<AssetMaintenance> findByAssetIdOrderByStartedAtDesc(String assetId);
}
