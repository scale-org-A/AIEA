package com.eduaudit.be.domain.course;

import com.eduaudit.be.domain.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    boolean existsByCourseCode(String courseCode);
    Optional<Course> findByCourseCode(String courseCode);
    List<Course> findByInstructorOrderByCreatedAtDesc(User instructor);
    Optional<Course> findByIdAndInstructor(Long id, User instructor);
}
