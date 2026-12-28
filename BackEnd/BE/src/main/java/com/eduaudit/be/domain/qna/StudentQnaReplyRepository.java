package com.eduaudit.be.domain.qna;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentQnaReplyRepository extends JpaRepository<StudentQnaReply, Long> {
    List<StudentQnaReply> findByQnaInOrderByCreatedAtAsc(List<StudentQna> qnas);
}
