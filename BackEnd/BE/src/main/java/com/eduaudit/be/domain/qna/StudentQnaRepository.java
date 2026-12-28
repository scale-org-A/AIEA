package com.eduaudit.be.domain.qna;

import com.eduaudit.be.domain.user.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface StudentQnaRepository extends JpaRepository<StudentQna, Long> {
    Page<StudentQna> findByUser(User user, Pageable pageable);
    Page<StudentQna> findByUserAndCourseId(User user, Long courseId, Pageable pageable);
    Page<StudentQna> findByCourseId(Long courseId, Pageable pageable);
    Page<StudentQna> findByCourseIdIn(Collection<Long> courseIds, Pageable pageable);
    Page<StudentQna> findByResolved(boolean resolved, Pageable pageable);
    Page<StudentQna> findByCourseIdAndResolved(Long courseId, boolean resolved, Pageable pageable);
    Page<StudentQna> findByCourseIdInAndResolved(Collection<Long> courseIds, boolean resolved, Pageable pageable);
}
