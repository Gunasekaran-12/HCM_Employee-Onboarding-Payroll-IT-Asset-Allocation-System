package com.company.hcm.auth.repository;

import com.company.hcm.auth.entity.LoginHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginHistoryRepository extends JpaRepository<LoginHistory, String> {
    Page<LoginHistory> findAllByOrderByAttemptedAtDesc(Pageable pageable);
    Page<LoginHistory> findByEmailOrderByAttemptedAtDesc(String email, Pageable pageable);
}
