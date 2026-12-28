package com.eduaudit.be.domain.user;

import java.util.Locale;

public enum UserRole {
    INSTRUCTOR, STUDENT, ADMIN;

    public static UserRole from(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Role is null");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("TEACHER".equals(normalized)) {
            return INSTRUCTOR;
        }
        return UserRole.valueOf(normalized);
    }
}
