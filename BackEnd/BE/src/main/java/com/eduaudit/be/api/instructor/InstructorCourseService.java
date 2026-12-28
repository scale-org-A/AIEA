package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorCourseResponse;
import com.eduaudit.be.api.instructor.dto.InstructorCourseUpdateRequest;
import com.eduaudit.be.api.instructor.dto.InstructorCourseUpdateResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstructorCourseService {

    private static final int COURSE_CODE_LENGTH = 8;
    private static final int MAX_CODE_GENERATION_ATTEMPTS = 30;
    private static final long MAX_SYLLABUS_SIZE = 10L * 1024 * 1024; // 10MB
    private static final String COURSE_CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CourseRepository courseRepository;
    private final AuditJobRepository auditJobRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    @Value("${app.demo-mode:false}")
    private boolean demoMode;

    @Transactional
    public InstructorCourseResponse createCourse(
            Long userId,
            String name,
            MultipartFile syllabusFile,
            String syllabusText
    ) {
        return createCourse(userId, name, syllabusFile, syllabusText, null);
    }

    @Transactional
    public InstructorCourseResponse createCourse(
            Long userId,
            String name,
            MultipartFile syllabusFile,
            String syllabusText,
            List<String> learningObjectives
    ) {
        User instructor = getUser(userId);
        String normalizedName = normalizeRequiredText(name, "name은 필수입니다.");
        validateSyllabusFileSize(syllabusFile);
        byte[] syllabusData = readSyllabusBytes(syllabusFile);
        validateSyllabusFileType(syllabusFile, syllabusData);

        String normalizedSyllabusText = normalizeOptionalText(syllabusText);
        List<String> normalizedLearningObjectives = normalizeLearningObjectives(learningObjectives);

        Course courseToSave = Course.builder()
                .courseCode(generateUniqueCourseCode())
                .name(normalizedName)
                .instructor(instructor)
                .syllabusData(syllabusData)
                .syllabusOriginalFileName(syllabusFile.getOriginalFilename())
                .syllabusContentType(resolveContentType(syllabusFile))
                .syllabusText(normalizedSyllabusText)
                .learningObjectives(String.join("\n", normalizedLearningObjectives))
                .build();

        Course saved;
        try {
            saved = courseRepository.save(courseToSave);
        } catch (DataIntegrityViolationException e) {
            log.warn("Failed to save course: userId={}, courseName={}, fileName={}",
                    userId,
                    normalizedName,
                    syllabusFile.getOriginalFilename(),
                    e);
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "과목 정보를 저장할 수 없습니다. 데이터베이스 제약 조건을 확인해주세요."
            );
        }

        return toResponse(saved);
    }

    public List<InstructorCourseResponse> listCourses(Long userId) {
        User instructor = getUser(userId);
        return courseRepository.findByInstructorOrderByCreatedAtDesc(instructor).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public InstructorCourseUpdateResponse updateCourse(
            Long userId,
            Long courseId,
            InstructorCourseUpdateRequest req
    ) {
        if (req == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "수정 요청 본문이 필요합니다.");
        }

        Course course = getOwnCourse(userId, courseId);
        String normalizedName = normalizeRequiredText(req.name(), "name은 비워둘 수 없습니다.");
        String normalizedSyllabusText = req.syllabusText() != null
                ? normalizeOptionalText(req.syllabusText())
                : course.getSyllabusText();

        List<String> normalizedLearningObjectives = req.learningObjectives() != null
                ? normalizeLearningObjectives(req.learningObjectives())
                : course.getLearningObjectivesList();

        course.updateBasicInfo(normalizedName, normalizedSyllabusText, normalizedLearningObjectives);
        Course updated = courseRepository.save(course);

        return new InstructorCourseUpdateResponse(
                updated.getId(),
                updated.getName(),
                updated.getSyllabusText(),
                updated.getLearningObjectivesList(),
                updated.getUpdatedAt()
        );
    }

    @Transactional
    public void deleteCourse(Long userId, Long courseId) {
        Course course = getOwnCourse(userId, courseId);
        if (auditJobRepository.existsByCourseId(course.getId())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "등록된 포스팅이 있어 강좌를 삭제할 수 없습니다.");
        }
        enrollmentRepository.deleteByCourseId(course.getId());
        courseRepository.delete(course);
    }

    String generateUniqueCourseCode() {
        for (int attempt = 0; attempt < MAX_CODE_GENERATION_ATTEMPTS; attempt++) {
            String candidate = randomCourseCode();
            if (!courseRepository.existsByCourseCode(candidate)) {
                return candidate;
            }
        }
        throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "과목 코드 생성에 실패했습니다. 다시 시도해주세요.");
    }

    private String randomCourseCode() {
        StringBuilder sb = new StringBuilder(COURSE_CODE_LENGTH);
        for (int i = 0; i < COURSE_CODE_LENGTH; i++) {
            int index = SECURE_RANDOM.nextInt(COURSE_CODE_CHARS.length());
            sb.append(COURSE_CODE_CHARS.charAt(index));
        }
        return sb.toString();
    }

    private InstructorCourseResponse toResponse(Course course) {
        return new InstructorCourseResponse(
                course.getId(),
                course.getCourseCode(),
                course.getName(),
                course.getLearningObjectivesList(),
                course.getCreatedAt()
        );
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private Course getOwnCourse(Long userId, Long courseId) {
        if (courseId == null || courseId <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseId는 1 이상의 정수여야 합니다.");
        }
        User instructor = getUser(userId);
        return courseRepository.findByIdAndInstructor(courseId, instructor)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_ACCESS_DENIED));
    }

    private String normalizeRequiredText(String value, String message) {
        if (value == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, message);
        }
        String normalized = value.trim();
        if (normalized.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, message);
        }
        return normalized;
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.isBlank()) {
            return null;
        }
        return normalized;
    }

    private List<String> normalizeLearningObjectives(List<String> learningObjectives) {
        if (learningObjectives == null) {
            return List.of();
        }
        return learningObjectives.stream()
                .map(this::normalizeOptionalText)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .toList();
    }

    private void validateSyllabusFileSize(MultipartFile syllabusFile) {
        if (syllabusFile == null || syllabusFile.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "syllabusFile은 필수입니다.");
        }
        if (syllabusFile.getSize() > MAX_SYLLABUS_SIZE) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE, "강의계획서 크기가 10MB를 초과했습니다.");
        }
    }

    private void validateSyllabusFileType(MultipartFile syllabusFile, byte[] syllabusData) {
        String contentType = syllabusFile.getContentType();
        String originalFilename = syllabusFile.getOriginalFilename();
        boolean pdfContentType = contentType != null && contentType.toLowerCase(Locale.ROOT).contains("pdf");
        boolean pdfExtension = originalFilename != null
                && originalFilename.toLowerCase(Locale.ROOT).endsWith(".pdf");
        if (pdfContentType || pdfExtension || isPdfMagic(syllabusData)) {
            return;
        }

        if (demoMode && (isPngFile(contentType, originalFilename) || isPngMagic(syllabusData))) {
            return;
        }

        throw new AppException(ErrorCode.INVALID_FILE_TYPE, "강의계획서는 PDF 파일만 업로드할 수 있습니다. (데모 모드에서는 PNG 허용)");
    }

    private boolean isPngFile(String contentType, String originalFilename) {
        boolean pngContentType = contentType != null
                && contentType.toLowerCase(Locale.ROOT).contains("image/png");
        boolean pngExtension = originalFilename != null
                && originalFilename.toLowerCase(Locale.ROOT).endsWith(".png");
        return pngContentType || pngExtension;
    }

    private boolean isPdfMagic(byte[] data) {
        if (data == null || data.length < 5) {
            return false;
        }
        return data[0] == 0x25
                && data[1] == 0x50
                && data[2] == 0x44
                && data[3] == 0x46
                && data[4] == 0x2D;
    }

    private boolean isPngMagic(byte[] data) {
        if (data == null || data.length < 8) {
            return false;
        }
        return (data[0] & 0xFF) == 0x89
                && data[1] == 0x50
                && data[2] == 0x4E
                && data[3] == 0x47
                && data[4] == 0x0D
                && data[5] == 0x0A
                && data[6] == 0x1A
                && data[7] == 0x0A;
    }

    private byte[] readSyllabusBytes(MultipartFile syllabusFile) {
        try {
            return syllabusFile.getBytes();
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "강의계획서 파일 처리 중 오류가 발생했습니다.");
        }
    }

    private String resolveContentType(MultipartFile syllabusFile) {
        String contentType = syllabusFile.getContentType();
        if (contentType == null || contentType.isBlank()) {
            return "application/octet-stream";
        }
        return contentType.trim();
    }
}
