package com.eduaudit.be.api.auth.dto;

import com.eduaudit.be.domain.user.User;

public record UserResponse(
        Long id,
        String email,
        String name,
        String role,
        String approvalStatus,
        String school,
        String department,
        Integer studentGrade,
        Integer studentClass,
        Integer studentNumber,
        String schoolLevel,
        Integer studentId
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getRole().name(),
                user.getApprovalStatus() != null ? user.getApprovalStatus().name() : null,
                user.getSchool(),
                user.getDepartment(),
                user.getStudentGrade(),
                user.getStudentClass(),
                user.getStudentNumber(),
                user.getSchoolLevel(),
                user.getStudentId()
        );
    }
}
