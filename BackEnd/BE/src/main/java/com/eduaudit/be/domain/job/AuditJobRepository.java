package com.eduaudit.be.domain.job;

import com.eduaudit.be.domain.user.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AuditJobRepository extends JpaRepository<AuditJob, Long> {
    Optional<AuditJob> findByJobId(String jobId);
    Page<AuditJob> findByUser(User user, Pageable pageable);
    Page<AuditJob> findByStatus(JobStatus status, Pageable pageable);
    Page<AuditJob> findByUserAndStatus(User user, JobStatus status, Pageable pageable);
    Page<AuditJob> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<AuditJob> findByUserAndCreatedAtBetweenOrderByCreatedAtAsc(User user, LocalDateTime from, LocalDateTime to);
    List<AuditJob> findByUserAndCourseIdAndCreatedAtBetweenOrderByCreatedAtAsc(
            User user, Long courseId, LocalDateTime from, LocalDateTime to);
    boolean existsByCourseId(Long courseId);
    List<AuditJob> findByCourseIdOrderByCreatedAtDesc(Long courseId);
    List<AuditJob> findByCourseId(Long courseId, Sort sort);
    List<AuditJob> findByCourseIdIn(Collection<Long> courseIds, Sort sort);
}
