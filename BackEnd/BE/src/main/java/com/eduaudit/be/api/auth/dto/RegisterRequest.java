package com.eduaudit.be.api.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank @Email String email,
    @NotBlank @Size(min = 8) @Pattern(
        regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[@$!%*#?&])[A-Za-z\\d@$!%*#?&]{8,}$",
        message = "비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다.")
    String password,
    @NotBlank @Size(min = 2, max = 50) String name,
    @NotBlank String role,
    String school,
    String department,
    Integer studentGrade,
    Integer studentClass,
    Integer studentNumber,
    String schoolLevel,
    Integer studentId,
    Boolean privacyPolicyAgreed
) {}
