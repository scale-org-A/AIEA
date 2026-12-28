package com.eduaudit.be.service.audit;

import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.guideline.Guideline;
import com.eduaudit.be.domain.guideline.GuidelineRepository;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.job.JobStatus;
import com.eduaudit.be.service.alignment.LearningObjectiveAlignmentResult;
import com.eduaudit.be.service.alignment.LearningObjectiveAlignmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditOrchestrator {
    private final AuditJobRepository auditJobRepository;
    private final CourseRepository courseRepository;
    private final GuidelineRepository guidelineRepository;
    private final SttService sttService;
    private final ComplianceService complianceService;
    private final LearningObjectiveAlignmentService learningObjectiveAlignmentService;
    private final FileService fileService;

    /**
     * 비동기로 전체 감사 파이프라인을 실행.
     * UploadController에서 jobId + tempFilePath를 전달받아 실행.
     */
    @Async("auditTaskExecutor")
    public void processAuditJob(String jobId, Path filePath, Long guidelineId) {
        MDC.put("jobId", jobId);
        List<Path> tempFiles = List.of(filePath);

        try {
            // 1. PROCESSING
            updateJobStatus(jobId, JobStatus.PROCESSING, 10);
            log.info("Started processing job {}", jobId);

            // 2. STT
            String transcript = sttService.transcribe(filePath, jobId);
            updateJobStatus(jobId, JobStatus.STT_COMPLETE, 60);
            saveTranscript(jobId, transcript);
            log.info("STT complete for job {}", jobId);

            // 3. 가이드라인 로드
            String guidelineContent = loadGuidelineContent(jobId, guidelineId);

            // 4. 감사 분석
            updateJobStatus(jobId, JobStatus.ANALYZING, 80);
            Course course = resolveCourse(jobId);
            String auditResult = null;
            if (course != null && !course.getLearningObjectivesList().isEmpty()) {
                LearningObjectiveAlignmentResult alignmentResult =
                        learningObjectiveAlignmentService.analyze(course, transcript);
                auditResult = learningObjectiveAlignmentService.toAuditResultJson(alignmentResult);
            }
            if (auditResult == null || auditResult.isBlank()) {
                auditResult = complianceService.auditTranscript(transcript, guidelineContent);
            }
            log.info("Compliance analysis complete for job {}", jobId);

            // 5. 완료
            completeJob(jobId, transcript, auditResult, guidelineContent);
            log.info("Job {} completed successfully", jobId);

        } catch (Exception e) {
            log.error("Job {} failed: {}", jobId, e.getMessage(), e);
            failJob(jobId, e.getMessage());
        } finally {
            fileService.cleanupFiles(tempFiles);
            MDC.clear();
        }
    }

    private void updateJobStatus(String jobId, JobStatus status, int progress) {
        AuditJob job = auditJobRepository.findByJobId(jobId)
                .orElseThrow(() -> new IllegalStateException("Job not found: " + jobId));
        job.updateStatus(status);
        job.updateProgress(progress);
        auditJobRepository.save(job);
    }

    private void saveTranscript(String jobId, String transcript) {
        AuditJob job = auditJobRepository.findByJobId(jobId)
                .orElseThrow(() -> new IllegalStateException("Job not found: " + jobId));
        job.saveTranscript(transcript);
        auditJobRepository.save(job);
    }

    private Course resolveCourse(String jobId) {
        AuditJob job = auditJobRepository.findByJobId(jobId).orElse(null);
        if (job == null || job.getCourseId() == null) {
            return null;
        }
        return courseRepository.findById(job.getCourseId()).orElse(null);
    }

    private void completeJob(
            String jobId,
            String transcript,
            String auditResult,
            String guidelineContent
    ) {
        AuditJob job = auditJobRepository.findByJobId(jobId)
                .orElseThrow(() -> new IllegalStateException("Job not found: " + jobId));
        job.saveDebugSnapshots(guidelineContent, auditResult);
        job.complete(transcript, auditResult);
        auditJobRepository.save(job);
    }

    private void failJob(String jobId, String errorMessage) {
        AuditJob job = auditJobRepository.findByJobId(jobId)
                .orElseThrow(() -> new IllegalStateException("Job not found: " + jobId));
        job.fail(errorMessage);
        auditJobRepository.save(job);
    }

    private String loadGuidelineContent(String jobId, Long guidelineId) {
        if (guidelineId != null) {
            return guidelineRepository.findById(guidelineId)
                    .map(this::buildGuidelineText)
                    .orElseGet(this::loadDefaultGuidelineContent);
        }

        String courseBasedGuideline = loadCourseGuidelineContent(jobId);
        if (courseBasedGuideline != null) {
            return courseBasedGuideline;
        }
        return loadDefaultGuidelineContent();
    }

    private String buildGuidelineText(Guideline g) {
        return String.format("카테고리: %s\n제목: %s\n필수 주제: %s\n체크포인트: %s",
                g.getCategory(), g.getTitle(), g.getRequiredTopics(), g.getCheckpoints());
    }

    private String loadCourseGuidelineContent(String jobId) {
        AuditJob job = auditJobRepository.findByJobId(jobId).orElse(null);
        if (job == null || job.getCourseId() == null) {
            return null;
        }

        Course course = courseRepository.findById(job.getCourseId()).orElse(null);
        if (course == null) {
            return null;
        }

        String guidelineContent = buildCourseGuidelineContent(jobId, course);
        log.info("Using course guideline content: jobId={}, courseId={}", jobId, course.getId());
        return guidelineContent;
    }

    private String normalizeObjective(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\s+", " ").trim();
    }

    private String buildObjectiveCheckpoints(List<String> objectives) {
        StringBuilder sb = new StringBuilder();
        int weight = Math.max(1, (int) Math.round(100.0 / objectives.size()));
        for (int i = 0; i < objectives.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(i + 1)
                    .append(") ")
                    .append(objectives.get(i))
                    .append(" (weight=")
                    .append(weight)
                    .append(')');
        }
        return sb.toString();
    }

    private String loadDefaultGuidelineContent() {
        return guidelineRepository.findFirstByIsDefaultTrue()
                .map(this::buildGuidelineText)
                .orElse("일반 교육과정 가이드라인: 교육 목표 명확성, 내용 충실도, 학습자 수준 적합성을 평가합니다.");
    }

    private String buildCourseGuidelineContent(String jobId, Course course) {
        String courseName = course.getName() != null && !course.getName().isBlank()
                ? course.getName().trim()
                : "강좌";

        List<String> objectives = course.getLearningObjectivesList().stream()
                .map(this::normalizeObjective)
                .filter(value -> !value.isBlank())
                .toList();
        if (!objectives.isEmpty()) {
            String checkpoints = buildObjectiveCheckpoints(objectives);
            String requiredTopics = String.join(", ", objectives);
            return String.format(
                    "카테고리: 강의계획서 기반\n제목: %s 학습목표 점검\n필수 주제: %s\n체크포인트:\n%s",
                    courseName,
                    requiredTopics,
                    checkpoints
            );
        }

        String syllabusText = course.getSyllabusText();
        if (syllabusText != null && !syllabusText.isBlank()) {
            return String.format(
                    "과목명: %s\n강의계획서 원문:\n%s",
                    courseName,
                    syllabusText.trim()
            );
        }

        log.info("Falling back to default guideline content: jobId={}, courseId={}", jobId, course.getId());
        return loadDefaultGuidelineContent();
    }
}
