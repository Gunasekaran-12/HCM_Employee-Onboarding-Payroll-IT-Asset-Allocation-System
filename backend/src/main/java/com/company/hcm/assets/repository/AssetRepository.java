package com.company.hcm.assets.repository;

import com.company.hcm.assets.entity.Asset;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssetRepository extends JpaRepository<Asset, String> {

    @EntityGraph(attributePaths = {"category"})
    Optional<Asset> findById(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Asset a WHERE a.id = :id")
    Optional<Asset> findByIdForUpdate(@Param("id") String id);

    boolean existsByAssetTagIgnoreCase(String assetTag);
    boolean existsBySerialNumberIgnoreCase(String serialNumber);

    @EntityGraph(attributePaths = {"category"})
    List<Asset> findByAllocatedEmployeeId(String allocatedEmployeeId);

    @EntityGraph(attributePaths = {"category"})
    @Query("SELECT a FROM Asset a WHERE " +
           "(:search IS NULL OR LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.assetTag) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.serialNumber) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.model) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:category IS NULL OR UPPER(a.category.code) = UPPER(:category) OR a.category.id = :category) AND " +
           "(:status IS NULL OR UPPER(a.status) = UPPER(:status))")
    Page<Asset> findWithFilters(
            @Param("search") String search,
            @Param("category") String category,
            @Param("status") String status,
            Pageable pageable
    );

    long countByStatus(String status);

    @Query("SELECT a.status, COUNT(a) FROM Asset a GROUP BY a.status")
    List<Object[]> countGroupedByStatus();
}
