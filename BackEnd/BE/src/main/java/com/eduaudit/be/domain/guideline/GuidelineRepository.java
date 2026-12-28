package com.eduaudit.be.domain.guideline;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GuidelineRepository extends JpaRepository<Guideline, Long> {
    Page<Guideline> findByIsActiveTrue(Pageable pageable);
    Page<Guideline> findByCategoryAndIsActiveTrue(String category, Pageable pageable);
    Optional<Guideline> findFirstByIsDefaultTrue();
}
