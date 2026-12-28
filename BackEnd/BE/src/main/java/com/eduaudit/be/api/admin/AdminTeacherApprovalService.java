package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.TeacherApprovalActionResponse;
import com.eduaudit.be.api.admin.dto.TeacherApprovalListResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminTeacherApprovalService {

    private final UserRepository userRepository;

    public TeacherApprovalListResponse getPendingTeachers() {
        List<User> pendingTeachers = userRepository
                .findByRoleAndApprovalStatusOrderByCreatedAtAsc(UserRole.INSTRUCTOR, ApprovalStatus.PENDING);

        List<TeacherApprovalListResponse.TeacherApprovalSummary> teachers = pendingTeachers.stream()
                .map(user -> new TeacherApprovalListResponse.TeacherApprovalSummary(
                        user.getId(),
                        user.getEmail(),
                        user.getName(),
                        user.getSchool(),
                        user.getDepartment(),
                        user.getApprovalStatus() != null ? user.getApprovalStatus().name() : ApprovalStatus.APPROVED.name(),
                        user.getCreatedAt()
                ))
                .toList();

        return new TeacherApprovalListResponse(teachers);
    }

    @Transactional
    public TeacherApprovalActionResponse processTeacherApproval(Long teacherId, String action) {
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (teacher.getRole() != UserRole.INSTRUCTOR) {
            throw new AppException(ErrorCode.NOT_INSTRUCTOR_ACCOUNT);
        }

        ApprovalStatus targetStatus = parseAction(action);
        teacher.updateApprovalStatus(targetStatus);

        String message = targetStatus == ApprovalStatus.APPROVED
                ? "강사 계정이 승인되었습니다."
                : "강사 계정이 거절되었습니다.";

        return new TeacherApprovalActionResponse(teacher.getId(), targetStatus.name(), message);
    }

    private ApprovalStatus parseAction(String action) {
        if (action == null) {
            throw new AppException(ErrorCode.INVALID_APPROVAL_ACTION);
        }

        return switch (action.trim().toUpperCase()) {
            case "APPROVE", "APPROVED" -> ApprovalStatus.APPROVED;
            case "REJECT", "REJECTED" -> ApprovalStatus.REJECTED;
            default -> throw new AppException(ErrorCode.INVALID_APPROVAL_ACTION);
        };
    }
}
