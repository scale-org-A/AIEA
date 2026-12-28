package com.eduaudit.be.domain.enrollment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);
    boolean existsByCourseId(Long courseId);
    long deleteByCourseId(Long courseId);
    boolean existsByStudentIdAndCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);
    List<Enrollment> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Enrollment> findByStudentIdAndStatus(Long studentId, EnrollmentStatus status);
    @EntityGraph(attributePaths = {"course", "course.instructor"})
    List<Enrollment> findByStudentIdAndStatusOrderByCreatedAtDesc(Long studentId, EnrollmentStatus status);
    List<Enrollment> findByCourseIdAndStatusOrderByCreatedAtAsc(Long courseId, EnrollmentStatus status);
}
