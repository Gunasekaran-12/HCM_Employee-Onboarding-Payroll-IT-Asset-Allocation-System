package com.company.hcm.assets.repository;

import com.company.hcm.assets.entity.AssetExitRecovery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssetExitRecoveryRepository extends JpaRepository<AssetExitRecovery, String> {
    List<AssetExitRecovery> findByExitIdOrderByCreatedAtAsc(String exitId);
    List<AssetExitRecovery> findByEmployeeIdOrderByCreatedAtDesc(String employeeId);
    Optional<AssetExitRecovery> findByExitIdAndAssetId(String exitId, String assetId);
    long countByExitIdAndRecoveryStatus(String exitId, String recoveryStatus);
    long countByRecoveryStatus(String recoveryStatus);
}
