package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentCoursePostsResponse;
import com.eduaudit.be.api.student.dto.StudentCourseDetailResponse;
import com.eduaudit.be.api.student.dto.StudentCourseListResponse;
import com.eduaudit.be.api.student.dto.StudentLectureVideoResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.enrollment.Enrollment;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentStatus;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.job.JobStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    private final AuditJobRepository auditJobRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;

    public StudentCourseListResponse getCourses(Long studentUserId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        List<Enrollment> approvedEnrollments = enrollmentRepository.findByStudentIdAndStatusOrderByCreatedAtDesc(
                studentUserId,
                EnrollmentStatus.APPROVED
        );
        if (approvedEnrollments.isEmpty()) {
            return new StudentCourseListResponse(
                    List.of(),
                    new StudentCourseListResponse.Pagination(0, safeSize, 0, 1)
            );
        }

        Map<Long, Course> approvedCoursesById = new LinkedHashMap<>();
        for (Enrollment enrollment : approvedEnrollments) {
            Course course = enrollment.getCourse();
            if (course == null || course.getId() == null) {
                continue;
            }
            approvedCoursesById.putIfAbsent(course.getId(), course);
        }
        if (approvedCoursesById.isEmpty()) {
            return new StudentCourseListResponse(
                    List.of(),
                    new StudentCourseListResponse.Pagination(0, safeSize, 0, 1)
            );
        }

        Set<Long> approvedCourseIds = approvedCoursesById.keySet();

        List<AuditJob> jobs = auditJobRepository.findByCourseIdIn(
                approvedCourseIds,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Map<Long, List<AuditJob>> jobsByCourse = new LinkedHashMap<>();
        for (AuditJob job : jobs) {
            Long courseId = job.getCourseId();
            if (courseId == null || !approvedCourseIds.contains(courseId)) {
                continue;
            }
            jobsByCourse.computeIfAbsent(courseId, key -> new java.util.ArrayList<>()).add(job);
        }

        List<StudentCourseListResponse.StudentCourseSummary> allCourses = new ArrayList<>();
        for (Course course : approvedCoursesById.values()) {
            Long courseId = course.getId();
            List<AuditJob> courseJobs = jobsByCourse.getOrDefault(courseId, List.of());
            AuditJob latestJob = courseJobs.isEmpty() ? null : courseJobs.get(0);
            String instructorName = resolveInstructorName(course, latestJob);
            String latestPostTitle = latestJob != null ? latestJob.getTitle() : null;
            String title = buildCourseTitle(courseId, latestPostTitle, course.getName());
            int progress = calculateProgress(courseJobs);

            allCourses.add(new StudentCourseListResponse.StudentCourseSummary(
                    courseId,
                    title,
                    instructorName,
                    "",
                    progress
            ));
        }

        int total = allCourses.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / safeSize));
        int clampedPage = Math.min(safePage, totalPages - 1);

        int start = clampedPage * safeSize;
        int end = Math.min(start + safeSize, total);

        List<StudentCourseListResponse.StudentCourseSummary> items = allCourses.subList(start, end);

        return new StudentCourseListResponse(
                items,
                new StudentCourseListResponse.Pagination(clampedPage, safeSize, total, totalPages)
        );
    }

    public StudentCourseDetailResponse getCourseDetail(Long studentUserId, Long courseId) {
        verifyApprovedEnrollment(studentUserId, courseId);
        Course course = findCourseOrThrow(courseId);
        List<AuditJob> jobs = auditJobRepository.findByCourseIdOrderByCreatedAtDesc(courseId);
        String latestPostTitle = jobs.isEmpty() ? null : jobs.get(0).getTitle();
        String courseTitle = buildCourseTitle(courseId, latestPostTitle, course.getName());

        List<StudentCourseDetailResponse.LectureSummary> lectures = jobs
                .stream()
                .map(job -> new StudentCourseDetailResponse.LectureSummary(
                        job.getId(),
                        nonBlank(job.getTitle(), "포스팅"),
                        estimateDurationSec(job.getTranscription())
                ))
                .toList();

        return new StudentCourseDetailResponse(courseId, courseTitle, lectures);
    }

    public StudentCoursePostsResponse getCoursePosts(Long studentUserId, Long courseId) {
        verifyApprovedEnrollment(studentUserId, courseId);
        Course course = findCourseOrThrow(courseId);
        List<AuditJob> jobs = auditJobRepository.findByCourseIdOrderByCreatedAtDesc(courseId);
        String latestPostTitle = jobs.isEmpty() ? null : jobs.get(0).getTitle();
        String courseTitle = buildCourseTitle(courseId, latestPostTitle, course.getName());

        List<StudentCoursePostsResponse.PostSummary> posts = jobs.stream()
                .map(job -> new StudentCoursePostsResponse.PostSummary(
                        job.getId(),
                        nonBlank(job.getTitle(), "제목 없음"),
                        extractPostContent(job),
                        job.getStatus().name(),
                        "/api/student/posts/" + job.getId() + "/video",
                        job.getCreatedAt()
                ))
                .toList();

        return new StudentCoursePostsResponse(courseId, courseTitle, posts);
    }

    public StudentLectureVideoResponse getLectureVideo(Long studentUserId, Long lectureId) {
        AuditJob job = auditJobRepository.findById(lectureId)
                .orElseThrow(() -> new AppException(ErrorCode.LECTURE_NOT_FOUND));
        verifyLectureAccess(studentUserId, job);
        if (!hasRecordingData(job)) {
            throw new AppException(ErrorCode.LECTURE_NOT_FOUND);
        }

        OffsetDateTime expiresAt = OffsetDateTime.now().plusHours(1);
        String playbackUrl = "/api/student/posts/" + lectureId + "/video";
        return new StudentLectureVideoResponse(lectureId, playbackUrl, expiresAt);
    }

    public PostVideoData getPostVideo(Long studentUserId, Long postId) {
        AuditJob job = auditJobRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.LECTURE_NOT_FOUND));
        verifyLectureAccess(studentUserId, job);
        if (!hasRecordingData(job)) {
            throw new AppException(ErrorCode.LECTURE_NOT_FOUND, "재생 가능한 동영상이 없습니다.");
        }

        String mimeType = nonBlank(job.getRecordingMimeType(), "video/webm");
        String filename = nonBlank(job.getOriginalFileName(), "recording-" + postId + ".webm");
        return new PostVideoData(job.getRecordingData(), mimeType, filename);
    }

    private Course findCourseOrThrow(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
    }

    private void verifyApprovedEnrollment(Long studentUserId, Long courseId) {
        if (!enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(studentUserId, courseId, EnrollmentStatus.APPROVED)) {
            throw new AppException(ErrorCode.COURSE_ACCESS_DENIED);
        }
    }

    private void verifyLectureAccess(Long studentUserId, AuditJob job) {
        Long courseId = job.getCourseId();
        if (courseId == null) {
            throw new AppException(ErrorCode.COURSE_ACCESS_DENIED);
        }
        verifyApprovedEnrollment(studentUserId, courseId);
    }

    private int calculateProgress(List<AuditJob> jobs) {
        if (jobs.isEmpty()) {
            return 0;
        }
        long completed = jobs.stream()
                .filter(job -> job.getStatus() == JobStatus.COMPLETED)
                .count();
        return (int) Math.round((double) completed * 100 / jobs.size());
    }

    private String buildCourseTitle(Long courseId, String latestPostTitle, String courseName) {
        String normalizedTitle = nonBlank(latestPostTitle, nonBlank(courseName, "강좌"));
        return "강좌 " + courseId + " - " + normalizedTitle;
    }

    private String resolveInstructorName(Course course, AuditJob latestJob) {
        if (latestJob != null && latestJob.getUser() != null && latestJob.getUser().getName() != null) {
            String fromJob = latestJob.getUser().getName().trim();
            if (!fromJob.isBlank()) {
                return fromJob;
            }
        }
        if (course != null && course.getInstructor() != null && course.getInstructor().getName() != null) {
            String fromCourse = course.getInstructor().getName().trim();
            if (!fromCourse.isBlank()) {
                return fromCourse;
            }
        }
        return "담당 강사";
    }

    private String extractPostContent(AuditJob job) {
        String postContent = job.getPostContent();
        if (postContent != null && !postContent.isBlank()) {
            return postContent;
        }
        String transcript = job.getTranscription();
        if (transcript != null && !transcript.isBlank()) {
            return transcript;
        }
        String auditResult = job.getAuditResult();
        if (auditResult != null && !auditResult.isBlank()) {
            return auditResult;
        }
        return "포스팅 내용이 없습니다.";
    }

    private int estimateDurationSec(String transcript) {
        if (transcript == null || transcript.isBlank()) {
            return 0;
        }
        int words = transcript.trim().split("\\s+").length;
        return Math.max(30, Math.min(words * 2, 3600));
    }

    private boolean hasRecordingData(AuditJob job) {
        byte[] data = job.getRecordingData();
        return data != null && data.length > 0;
    }

    private String nonBlank(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }

    public record PostVideoData(byte[] bytes, String contentType, String filename) {
    }
}
