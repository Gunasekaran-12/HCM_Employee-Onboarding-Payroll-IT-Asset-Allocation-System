package com.company.hcm.intelligence.repository;

import com.company.hcm.intelligence.entity.AssetDepreciationLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AssetDepreciationLedgerRepository extends JpaRepository<AssetDepreciationLedger, String> {
    Optional<AssetDepreciationLedger> findByAssetId(String assetId);
}
