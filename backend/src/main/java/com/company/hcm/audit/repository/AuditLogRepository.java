package com.company.hcm.audit.repository;

import com.company.hcm.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<AuditLog> findByEntityTypeOrderByCreatedAtDesc(String entityType, Pageable pageable);
    Page<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId, Pageable pageable);

    List<AuditLog> findTop30ByChecksumSha256IsNotNullOrderByCreatedAtDesc();

    List<AuditLog> findAllByChecksumSha256IsNotNullOrderByCreatedAtAsc();

    @Query("""
        SELECT a FROM AuditLog a
        WHERE (:entityType IS NULL OR a.entityType = :entityType)
          AND (:action IS NULL OR a.action = :action)
          AND (:actor IS NULL OR LOWER(a.actorName) LIKE LOWER(CONCAT('%', :actor, '%')))
          AND (:correlationId IS NULL OR a.correlationId = :correlationId)
        ORDER BY a.createdAt DESC
        """)
    Page<AuditLog> searchComplianceLogs(
            @Param("entityType") String entityType,
            @Param("action") String action,
            @Param("actor") String actor,
            @Param("correlationId") String correlationId,
            Pageable pageable
    );
}
