package com.company.hcm.integration.repository;

import com.company.hcm.integration.entity.DomainEventOutbox;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DomainEventOutboxRepository extends JpaRepository<DomainEventOutbox, String> {
    Optional<DomainEventOutbox> findByIdempotencyKey(String idempotencyKey);

    List<DomainEventOutbox> findTop50ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            List<String> statuses,
            LocalDateTime now
    );

    Page<DomainEventOutbox> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<DomainEventOutbox> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    long countByStatus(String status);
}
