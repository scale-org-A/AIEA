package com.eduaudit.be.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    // Auth
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    ADMIN_ONLY_LOGIN(HttpStatus.FORBIDDEN, "관리자 계정은 관리자 로그인으로만 로그인할 수 있습니다."),
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "토큰이 만료되었습니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 리프레시 토큰입니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    INVALID_ROLE(HttpStatus.BAD_REQUEST, "허용되지 않는 역할입니다."),
    PRIVACY_POLICY_CONSENT_REQUIRED(HttpStatus.BAD_REQUEST, "개인정보보호정책 동의가 필요합니다."),
    INSTRUCTOR_PROFILE_REQUIRED(HttpStatus.BAD_REQUEST, "강사 회원가입에는 학교와 학과 정보가 필요합니다."),
    STUDENT_PROFILE_REQUIRED(HttpStatus.BAD_REQUEST, "학생 회원가입에는 학교와 학년/반/번호 정보가 필요합니다."),
    INSTRUCTOR_PENDING_APPROVAL(HttpStatus.FORBIDDEN, "강사 승인 대기 상태입니다."),
    INSTRUCTOR_REJECTED(HttpStatus.FORBIDDEN, "강사 승인 요청이 거절되었습니다."),
    NOT_INSTRUCTOR_ACCOUNT(HttpStatus.BAD_REQUEST, "강사 계정이 아닙니다."),
    INVALID_APPROVAL_ACTION(HttpStatus.BAD_REQUEST, "유효하지 않은 승인 처리 요청입니다."),

    // Job
    JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "작업을 찾을 수 없습니다."),
    JOB_ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 작업에 접근 권한이 없습니다."),
    COURSE_NOT_FOUND(HttpStatus.NOT_FOUND, "강좌를 찾을 수 없습니다."),
    COURSE_ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 강좌에 접근 권한이 없습니다."),
    COURSE_CODE_NOT_FOUND(HttpStatus.NOT_FOUND, "과목코드에 해당하는 강좌를 찾을 수 없습니다."),
    ENROLLMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "수강신청 정보를 찾을 수 없습니다."),
    ENROLLMENT_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 해당 과목에 수강신청한 상태입니다."),
    ENROLLMENT_ALREADY_DECIDED(HttpStatus.BAD_REQUEST, "이미 승인/거절 처리된 수강신청입니다."),
    LECTURE_NOT_FOUND(HttpStatus.NOT_FOUND, "강의를 찾을 수 없습니다."),
    QNA_NOT_FOUND(HttpStatus.NOT_FOUND, "Q&A를 찾을 수 없습니다."),
    QNA_ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 Q&A에 접근 권한이 없습니다."),
    QNA_ATTACHMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "첨부파일을 찾을 수 없습니다."),

    // File
    INVALID_FILE_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 파일 형식입니다."),
    FILE_TOO_LARGE(HttpStatus.valueOf(413), "파일 크기가 10MB를 초과했습니다."),
    FILE_PROCESSING_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "파일 처리 중 오류가 발생했습니다."),

    // Guideline
    GUIDELINE_NOT_FOUND(HttpStatus.NOT_FOUND, "가이드라인을 찾을 수 없습니다."),

    // Common
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;
}
