package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorDeviationResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostCreateResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostDetailResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostUpdateRequest;
import com.eduaudit.be.api.instructor.dto.InstructorPostUpdateResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostStatusResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostStatusType;
import com.eduaudit.be.api.instructor.dto.InstructorRecentPostsResponse;
import com.eduaudit.be.api.instructor.dto.InstructorSttInspectionResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.common.util.FileValidator;
import com.eduaudit.be.common.util.SafeMediaTypeResolver;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.guideline.Guideline;
import com.eduaudit.be.domain.guideline.GuidelineRepository;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.job.JobStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.service.alignment.LearningObjectiveAlignmentResult;
import com.eduaudit.be.service.alignment.LearningObjectiveAlignmentService;
import com.eduaudit.be.service.audit.AuditOrchestrator;
import com.eduaudit.be.service.audit.ComplianceService;
import com.eduaudit.be.service.audit.FileService;
import com.eduaudit.be.service.audit.SttService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstructorPostService {

    private static final long RECORDING_MAX_FILE_SIZE = 1536L * 1024 * 1024; // 1.5GB
    private static final String RECORDING_MAX_FILE_SIZE_MESSAGE = "녹화 파일 크기가 1.5GB를 초과했습니다.";
    private static final Pattern TOPIC_COMPARE_STRIP_PATTERN = Pattern.compile("[^\\p{L}\\p{N}]");
    private static final Pattern TOPIC_TOKEN_PATTERN = Pattern.compile("[\\p{L}\\p{N}]+");

    private final FileValidator fileValidator;
    private final AuditJobRepository auditJobRepository;
    private final CourseRepository courseRepository;
    private final GuidelineRepository guidelineRepository;
    private final UserRepository userRepository;
    private final AuditOrchestrator auditOrchestrator;
    @SuppressWarnings("unused")
    private final ComplianceService complianceService;
    private final LearningObjectiveAlignmentService learningObjectiveAlignmentService;
    private final SttService sttService;
    private final FileService fileService;
    private final ObjectMapper objectMapper;

    @Transactional
    public InstructorPostCreateResponse createPost(
            Long userId,
            String title,
            String content,
            Long courseId,
            MultipartFile recordingFile) {
        return createPost(userId, title, content, courseId, null, recordingFile);
    }

    @Transactional
    public InstructorPostCreateResponse createPost(
            Long userId,
            String title,
            String content,
            Long courseId,
            List<String> learningObjectives,
            MultipartFile recordingFile) {
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "title/content는 필수입니다.");
        }
        if (courseId == null || courseId <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseId는 1 이상의 정수여야 합니다.");
        }

        fileValidator.validate(recordingFile, RECORDING_MAX_FILE_SIZE, RECORDING_MAX_FILE_SIZE_MESSAGE);
        String trimmedTitle = title.trim();
        String trimmedContent = content.trim();
        byte[] recordingData = readRecordingBytes(recordingFile);
        if (recordingData.length == 0) {
            throw new AppException(ErrorCode.INVALID_FILE_TYPE, "녹화 파일이 비어 있습니다.");
        }
        String recordingMimeType = resolveRecordingMimeType(recordingFile);
        log.info("Creating post: courseId={}, title='{}', recordingBytes={}, mime={}",
                courseId, trimmedTitle, recordingData.length, recordingMimeType);

        User user = getUser(userId);
        Course course = validateCourseOwnership(user, courseId);
        updateCourseLearningObjectives(course, learningObjectives);
        String analysisJobId = UUID.randomUUID().toString();
        AuditJob job = auditJobRepository.save(AuditJob.builder()
                .jobId(analysisJobId)
                .user(user)
                .status(JobStatus.QUEUED)
                .title(trimmedTitle)
                .courseId(courseId)
                .originalFileName(recordingFile.getOriginalFilename())
                .postContent(trimmedContent)
                .recordingData(recordingData)
                .recordingMimeType(recordingMimeType)
                .progress(0)
                .build());

        Path tempFile = fileService.saveMultipartToTemp(recordingFile, "post_" + analysisJobId);
        auditOrchestrator.processAuditJob(analysisJobId, tempFile, null);

        return new InstructorPostCreateResponse(
                job.getId(),
                analysisJobId,
                InstructorPostStatusType.ANALYZING,
                "/api/instructor/posts/" + job.getId() + "/status"
        );
    }

    public InstructorPostStatusResponse getStatus(Long userId, Long postId) {
        AuditJob job = getOwnJob(userId, postId);
        Integer score = extractOverallScore(job);
        Integer gapRate = score != null ? 100 - score : null;
        return new InstructorPostStatusResponse(
                job.getId(),
                toPostStatus(job.getStatus()),
                score,
                gapRate,
                job.getCompletedAt()
        );
    }

    public InstructorPostDetailResponse getPostDetail(Long userId, Long postId) {
        AuditJob job = getOwnJob(userId, postId);
        Course course = findCourse(job.getCourseId());
        return new InstructorPostDetailResponse(
                job.getId(),
                job.getTitle(),
                job.getPostContent(),
                job.getCourseId(),
                course != null ? course.getLearningObjectivesList() : List.of(),
                toPostStatus(job.getStatus()),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }

    @Transactional
    public InstructorSttInspectionResponse recalculateGapRate(Long userId, Long postId) {
        AuditJob job = getOwnJob(userId, postId);
        byte[] recordingData = job.getRecordingData();
        if (recordingData == null || recordingData.length == 0) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "재산출할 녹화 파일을 찾지 못했습니다.");
        }

        Path tempFile = createInspectionTempFile(job, recordingData);
        try {
            SttService.TranscribeResult sttResult = sttService.transcribeWithAttemptInfo(tempFile, job.getJobId());
            String transcript = sttResult.transcript();
            String guidelineContent = resolveGuidelineContent(job.getCourseId());
            Course course = findCourse(job.getCourseId());
            String auditResult = null;
            if (course != null && !course.getLearningObjectivesList().isEmpty()) {
                LearningObjectiveAlignmentResult alignmentResult = learningObjectiveAlignmentService.analyze(course, transcript);
                auditResult = learningObjectiveAlignmentService.toAuditResultJson(alignmentResult);
            }
            if (auditResult == null || auditResult.isBlank()) {
                auditResult = complianceService.auditTranscript(transcript, guidelineContent);
            }

            job.saveDebugSnapshots(guidelineContent, auditResult);
            job.complete(transcript, auditResult);
            AuditJob saved = auditJobRepository.save(job);
            return toInspectionResponse(saved, transcript, extractAuditEvidence(saved.getAuditResult()));
        } finally {
            fileService.cleanupFile(tempFile);
        }
    }

    public InstructorSttInspectionResponse inspectStt(Long userId, Long postId) {
        return recalculateGapRate(userId, postId);
    }

    public InstructorRecentPostsResponse getRecent(Long userId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        User user = getUser(userId);
        List<InstructorRecentPostsResponse.Item> items = auditJobRepository
                .findByUserOrderByCreatedAtDesc(
                        user,
                        PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"))
                )
                .stream()
                .map(job -> new InstructorRecentPostsResponse.Item(
                        job.getId(),
                        job.getTitle(),
                        toPostStatus(job.getStatus()),
                        job.getCreatedAt(),
                        extractOverallScore(job)
                ))
                .toList();
        return new InstructorRecentPostsResponse(items);
    }

    @Transactional
    public InstructorPostUpdateResponse updatePost(
            Long userId,
            Long postId,
            InstructorPostUpdateRequest req) {
        if (req == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "수정 요청 본문이 필요합니다.");
        }

        AuditJob job = getOwnJob(userId, postId);
        String nextTitle = req.title() != null ? req.title().trim() : job.getTitle();
        String nextContent = req.content() != null ? req.content().trim() : job.getPostContent();
        Long nextCourseId = req.courseId() != null ? req.courseId() : job.getCourseId();

        if (nextTitle == null || nextTitle.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "title은 비워둘 수 없습니다.");
        }
        if (req.content() != null && req.content().trim().isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "content는 공백만 입력할 수 없습니다.");
        }
        if (nextCourseId == null || nextCourseId <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseId는 1 이상의 정수여야 합니다.");
        }

        Course course = validateCourseOwnership(job.getUser(), nextCourseId);
        if (req.learningObjectives() != null) {
            updateCourseLearningObjectives(course, req.learningObjectives());
        }
        job.updatePostMeta(nextTitle, nextContent, nextCourseId);
        auditJobRepository.save(job);

        return new InstructorPostUpdateResponse(
                job.getId(),
                job.getTitle(),
                job.getPostContent(),
                job.getCourseId(),
                course.getLearningObjectivesList(),
                job.getUpdatedAt()
        );
    }

    @Transactional
    public void deletePost(Long userId, Long postId) {
        AuditJob job = getOwnJob(userId, postId);
        auditJobRepository.delete(job);
    }

    public InstructorDeviationResponse getDeviation(Long userId, LocalDate from, LocalDate to, Long courseId) {
        User user = getUser(userId);
        LocalDate startDate = from != null ? from : LocalDate.now().minusDays(30);
        LocalDate endDate = to != null ? to : LocalDate.now();
        if (endDate.isBefore(startDate)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "to는 from 이후 날짜여야 합니다.");
        }

        LocalDateTime fromAt = startDate.atStartOfDay();
        LocalDateTime toAt = endDate.atTime(LocalTime.MAX);

        List<AuditJob> jobs = courseId == null
                ? auditJobRepository.findByUserAndCreatedAtBetweenOrderByCreatedAtAsc(user, fromAt, toAt)
                : auditJobRepository.findByUserAndCourseIdAndCreatedAtBetweenOrderByCreatedAtAsc(user, courseId, fromAt, toAt);

        List<InstructorDeviationResponse.SeriesItem> series = jobs.stream()
                .map(job -> {
                    Integer score = extractOverallScore(job);
                    if (score == null) {
                        return null;
                    }
                    return new InstructorDeviationResponse.SeriesItem(
                            job.getId(),
                            job.getTitle(),
                            job.getCreatedAt(),
                            score,
                            100 - score
                    );
                })
                .filter(item -> item != null)
                .toList();

        int lectureCount = series.size();
        int avgAlignment = lectureCount == 0
                ? 0
                : (int) Math.round(series.stream().mapToInt(InstructorDeviationResponse.SeriesItem::alignmentScore).average().orElse(0));
        int avgGapRate = lectureCount == 0 ? 0 : 100 - avgAlignment;

        return new InstructorDeviationResponse(
                new InstructorDeviationResponse.Summary(lectureCount, avgAlignment, avgGapRate),
                series
        );
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private Course findCourse(Long courseId) {
        if (courseId == null) {
            return null;
        }
        return courseRepository.findById(courseId).orElse(null);
    }

    private Course validateCourseOwnership(User user, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        if (!course.getInstructor().getId().equals(user.getId())) {
            throw new AppException(ErrorCode.COURSE_ACCESS_DENIED);
        }
        return course;
    }

    private void updateCourseLearningObjectives(Course course, List<String> learningObjectives) {
        if (course == null || learningObjectives == null) {
            return;
        }
        course.updateLearningObjectives(normalizeLearningObjectives(learningObjectives));
        courseRepository.save(course);
    }

    private List<String> normalizeLearningObjectives(List<String> learningObjectives) {
        return learningObjectives.stream()
                .map(this::normalizeObjective)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList();
    }

    private AuditJob getOwnJob(Long userId, Long postId) {
        AuditJob job = auditJobRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.JOB_NOT_FOUND));
        if (!job.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.JOB_ACCESS_DENIED);
        }
        return job;
    }

    private InstructorPostStatusType toPostStatus(JobStatus status) {
        return switch (status) {
            case QUEUED -> InstructorPostStatusType.UPLOADED;
            case PROCESSING -> InstructorPostStatusType.TRANSCRIBING;
            case STT_COMPLETE, ANALYZING -> InstructorPostStatusType.ANALYZING;
            case COMPLETED -> InstructorPostStatusType.COMPLETED;
            case FAILED -> InstructorPostStatusType.FAILED;
        };
    }

    private Integer extractOverallScore(AuditJob job) {
        return extractOverallScore(job.getAuditResult());
    }

    private InstructorSttInspectionResponse toInspectionResponse(
            AuditJob job,
            String transcript,
            AuditEvidence auditEvidence
    ) {
        Integer overallAlignment = auditEvidence.overallAlignment() != null
                ? auditEvidence.overallAlignment()
                : auditEvidence.overallScore();
        Integer gapRate = auditEvidence.overallGapRate() != null
                ? auditEvidence.overallGapRate()
                : (overallAlignment != null ? 100 - overallAlignment : null);
        String lecturePrompt = buildInspectionPrompt(job.getCourseId(), transcript, gapRate);

        return new InstructorSttInspectionResponse(
                gapRate,
                lecturePrompt,
                auditEvidence.compliance(),
                auditEvidence.overallScore(),
                overallAlignment,
                auditEvidence.analysisState(),
                auditEvidence.analysisMessage(),
                auditEvidence.checklist(),
                auditEvidence.missingTopics(),
                auditEvidence.recommendations(),
                auditEvidence.summary(),
                buildDebugInfo(job)
        );
    }

    private Integer extractOverallScore(String auditResult) {
        JsonNode root = parseAuditResultRoot(auditResult);
        if (root == null) {
            return null;
        }
        Integer overallAlignment = parseBoundedScore(root.path("overallAlignment"));
        if (overallAlignment != null) {
            return overallAlignment;
        }
        return parseBoundedScore(root.path("overallScore"));
    }

    private AuditEvidence extractAuditEvidence(String auditResult) {
        JsonNode root = parseAuditResultRoot(auditResult);
        if (root == null) {
            return AuditEvidence.empty();
        }

        List<InstructorSttInspectionResponse.ChecklistItem> checklist = parseChecklist(root.path("checklist"));
        List<String> missingTopics = sanitizeMissingTopics(
                parseStringArray(root.path("missingTopics")),
                checklist
        );

        return new AuditEvidence(
                parseNullableText(root.path("analysisState")),
                parseNullableText(root.path("analysisMessage")),
                parseCompliance(root.path("compliance")),
                parseBoundedScore(root.path("overallAlignment")),
                parseBoundedScore(root.path("overallScore")),
                parseBoundedScore(root.path("overallGapRate")),
                checklist,
                missingTopics,
                parseStringArray(root.path("recommendations")),
                parseNullableText(root.path("summary"))
        );
    }

    private JsonNode parseAuditResultRoot(String auditResult) {
        if (auditResult == null || auditResult.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(auditResult);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Integer parseBoundedScore(JsonNode scoreNode) {
        if (scoreNode == null || scoreNode.isMissingNode() || scoreNode.isNull()) {
            return null;
        }

        if (scoreNode.isIntegralNumber()) {
            return clampScore(scoreNode.asInt());
        }

        if (scoreNode.isNumber()) {
            return clampScore((int) Math.round(scoreNode.asDouble()));
        }

        if (scoreNode.isTextual()) {
            String raw = parseNullableText(scoreNode);
            if (raw == null) {
                return null;
            }
            try {
                return clampScore(Integer.parseInt(raw));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }

    private String parseCompliance(JsonNode complianceNode) {
        String compliance = parseNullableText(complianceNode);
        if (compliance == null) {
            return null;
        }

        String normalized = compliance.toUpperCase(Locale.ROOT);
        if (normalized.equals("PASS") || normalized.equals("PARTIAL") || normalized.equals("FAIL")) {
            return normalized;
        }
        return null;
    }

    private List<InstructorSttInspectionResponse.ChecklistItem> parseChecklist(JsonNode checklistNode) {
        if (checklistNode == null || !checklistNode.isArray()) {
            return List.of();
        }

        List<InstructorSttInspectionResponse.ChecklistItem> checklist = new ArrayList<>();
        for (JsonNode itemNode : checklistNode) {
            String topic = sanitizeTopicText(parseNullableText(itemNode.path("topic")));
            if (topic == null) {
                continue;
            }
            boolean found = itemNode.path("found").asBoolean(false);
            String evidence = parseNullableText(itemNode.path("evidence"));
            Integer score = parseBoundedScore(itemNode.path("score"));
            Integer keywordScore = parseBoundedScore(itemNode.path("keywordScore"));
            Integer similarityScore = parseBoundedScore(itemNode.path("similarityScore"));
            checklist.add(new InstructorSttInspectionResponse.ChecklistItem(
                    topic,
                    found,
                    evidence,
                    score != null ? score : 0,
                    keywordScore != null ? keywordScore : 0,
                    similarityScore != null ? similarityScore : 0,
                    parseStringArray(itemNode.path("matchedKeywords"))
            ));
        }

        if (checklist.isEmpty()) {
            return List.of();
        }
        return List.copyOf(checklist);
    }

    private List<String> parseStringArray(JsonNode arrayNode) {
        if (arrayNode == null || !arrayNode.isArray()) {
            return List.of();
        }

        List<String> values = new ArrayList<>();
        for (JsonNode valueNode : arrayNode) {
            String value = parseNullableText(valueNode);
            if (value == null) {
                continue;
            }
            values.add(value);
        }

        if (values.isEmpty()) {
            return List.of();
        }
        return List.copyOf(values);
    }

    private List<String> sanitizeMissingTopics(
            List<String> parsedMissingTopics,
            List<InstructorSttInspectionResponse.ChecklistItem> checklist
    ) {
        List<String> unresolvedChecklistTopics = checklist.stream()
                .filter(item -> !item.found())
                .map(InstructorSttInspectionResponse.ChecklistItem::topic)
                .filter(this::isReadableTopic)
                .toList();

        List<String> readableMissingTopics = parsedMissingTopics.stream()
                .map(this::sanitizeTopicText)
                .filter(this::isReadableTopic)
                .toList();

        if (unresolvedChecklistTopics.isEmpty()) {
            return List.copyOf(readableMissingTopics);
        }

        if (readableMissingTopics.isEmpty()) {
            return List.copyOf(unresolvedChecklistTopics);
        }

        List<String> filtered = readableMissingTopics.stream()
                .filter(candidate -> isRelatedToUnresolvedTopic(candidate, unresolvedChecklistTopics))
                .toList();

        if (filtered.isEmpty()) {
            return List.copyOf(unresolvedChecklistTopics);
        }

        return List.copyOf(filtered);
    }

    private boolean isRelatedToUnresolvedTopic(String candidate, List<String> unresolvedChecklistTopics) {
        String normalizedCandidate = normalizeTopicForCompare(sanitizeTopicText(candidate));
        if (normalizedCandidate.isBlank()) {
            return false;
        }

        for (String topic : unresolvedChecklistTopics) {
            String normalizedTopic = normalizeTopicForCompare(sanitizeTopicText(topic));
            if (normalizedTopic.isBlank()) {
                continue;
            }
            if (normalizedCandidate.contains(normalizedTopic) || normalizedTopic.contains(normalizedCandidate)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeTopicForCompare(String topic) {
        if (topic == null) {
            return "";
        }
        String lowered = topic.toLowerCase(Locale.ROOT);
        return TOPIC_COMPARE_STRIP_PATTERN.matcher(lowered).replaceAll("");
    }

    private String sanitizeTopicText(String topic) {
        if (topic == null) {
            return null;
        }

        String normalized = topic.trim().replaceAll("\\s+", " ");
        if (normalized.isBlank()) {
            return null;
        }

        if (!isReadableTopicShape(normalized)) {
            return null;
        }

        return normalized;
    }

    private boolean isReadableTopic(String topic) {
        return sanitizeTopicText(topic) != null;
    }

    private boolean isReadableTopicShape(String topic) {
        if (containsInvalidTopicCharacters(topic)) {
            return false;
        }

        if (containsKoreanOrCjk(topic)) {
            return containsReadableWordChars(topic);
        }

        List<String> tokens = extractTopicTokens(topic);
        if (tokens.isEmpty()) {
            return false;
        }

        boolean hasLetter = tokens.stream().anyMatch(token -> token.codePoints().anyMatch(Character::isLetter));
        if (!hasLetter) {
            return false;
        }

        if (tokens.size() == 1) {
            return true;
        }

        if (tokens.size() <= 3) {
            if (tokens.stream().allMatch(token -> token.length() >= 2)) {
                return true;
            }
            return looksLikeTechAcronym(topic, tokens);
        }

        long shortTokens = tokens.stream().filter(token -> token.length() <= 1).count();
        double averageLength = tokens.stream().mapToInt(String::length).average().orElse(0.0);
        long strongTokens = tokens.stream().filter(token -> token.length() >= 3).count();
        return shortTokens == 0 && strongTokens >= 2 && averageLength >= 2.5;
    }

    private boolean containsReadableWordChars(String topic) {
        List<String> tokens = extractTopicTokens(topic);
        return !tokens.isEmpty();
    }

    private boolean containsKoreanOrCjk(String topic) {
        return topic.codePoints().anyMatch(codePoint -> {
            Character.UnicodeScript script = Character.UnicodeScript.of(codePoint);
            return script == Character.UnicodeScript.HANGUL || script == Character.UnicodeScript.HAN;
        });
    }

    private boolean containsInvalidTopicCharacters(String topic) {
        return topic.codePoints().anyMatch(codePoint -> {
            if (codePoint == 0xFFFD) {
                return true;
            }
            int type = Character.getType(codePoint);
            return type == Character.CONTROL
                    || type == Character.FORMAT
                    || type == Character.SURROGATE
                    || type == Character.PRIVATE_USE
                    || type == Character.UNASSIGNED;
        });
    }

    private boolean looksLikeTechAcronym(String topic, List<String> tokens) {
        if (topic.matches("^[A-Za-z](\\+\\+|#)?$")) {
            return true;
        }
        if (topic.matches("^[A-Za-z0-9]+$") && tokens.stream().allMatch(token -> token.length() >= 1)) {
            return tokens.stream().mapToInt(String::length).average().orElse(0.0) >= 2.0;
        }
        return false;
    }

    private List<String> extractTopicTokens(String topic) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOPIC_TOKEN_PATTERN.matcher(topic);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }

    private String parseNullableText(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }

        String raw = node.asText("");
        if (raw == null) {
            return null;
        }

        String normalized = raw.trim();
        if (normalized.isBlank()) {
            return null;
        }
        return normalized;
    }

    private int clampScore(int score) {
        return Math.max(0, Math.min(100, score));
    }

    private record AuditEvidence(
            String analysisState,
            String analysisMessage,
            String compliance,
            Integer overallAlignment,
            Integer overallScore,
            Integer overallGapRate,
            List<InstructorSttInspectionResponse.ChecklistItem> checklist,
            List<String> missingTopics,
            List<String> recommendations,
            String summary
    ) {
        private static AuditEvidence empty() {
            return new AuditEvidence(
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    List.of(),
                    List.of(),
                    List.of(),
                    null
            );
        }
    }

    private byte[] readRecordingBytes(MultipartFile recordingFile) {
        try {
            return recordingFile.getBytes();
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "녹화 파일 저장 중 오류가 발생했습니다.");
        }
    }

    private String resolveRecordingMimeType(MultipartFile recordingFile) {
        String contentType = recordingFile.getContentType();
        return SafeMediaTypeResolver.normalize(contentType, "video/webm");
    }

    private String resolveGuidelineContent(Long courseId) {
        String courseBasedGuideline = loadCourseGuidelineContent(courseId);
        if (courseBasedGuideline != null) {
            return courseBasedGuideline;
        }
        return loadDefaultGuidelineContent();
    }

    private String loadCourseGuidelineContent(Long courseId) {
        if (courseId == null) {
            return null;
        }

        Course course = courseRepository.findById(courseId).orElse(null);
        if (course == null) {
            return null;
        }

        String courseName = course.getName() != null && !course.getName().isBlank()
                ? course.getName().trim()
                : "강좌";

        List<String> objectives = course.getLearningObjectivesList().stream()
                .map(this::normalizeObjective)
                .filter(value -> !value.isBlank())
                .toList();
        if (objectives.isEmpty()) {
            String syllabusText = course.getSyllabusText();
            if (syllabusText != null && !syllabusText.isBlank()) {
                return String.format(
                        "과목명: %s\n강의계획서 원문:\n%s",
                        courseName,
                        syllabusText.trim()
                );
            }
            return loadDefaultGuidelineContent();
        }

        String checkpoints = buildObjectiveCheckpoints(objectives);
        String requiredTopics = String.join(", ", objectives);
        return String.format(
                "카테고리: 강의계획서 기반\n제목: %s 학습목표 점검\n필수 주제: %s\n체크포인트:\n%s",
                courseName,
                requiredTopics,
                checkpoints
        );
    }

    private String loadDefaultGuidelineContent() {
        return guidelineRepository.findFirstByIsDefaultTrue()
                .map(this::buildGuidelineText)
                .orElse("일반 교육과정 가이드라인: 교육 목표 명확성, 내용 충실도, 학습자 수준 적합성을 평가합니다.");
    }

    private String buildGuidelineText(Guideline guideline) {
        return String.format(
                "카테고리: %s\n제목: %s\n필수 주제: %s\n체크포인트: %s",
                guideline.getCategory(),
                guideline.getTitle(),
                guideline.getRequiredTopics(),
                guideline.getCheckpoints()
        );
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

    private String normalizeObjective(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\s+", " ").trim();
    }

    private InstructorSttInspectionResponse.DebugInfo buildDebugInfo(AuditJob job) {
        String guidelineSnapshot = job.getDebugGuidelineContent();
        String rawAuditSnapshot = job.getDebugAuditResultRaw();

        return new InstructorSttInspectionResponse.DebugInfo(
                guidelineSnapshot,
                nullableLength(guidelineSnapshot),
                rawAuditSnapshot,
                nullableLength(rawAuditSnapshot)
        );
    }

    private Integer nullableLength(String value) {
        if (value == null) {
            return null;
        }
        return value.length();
    }

    private Path createInspectionTempFile(AuditJob job, byte[] recordingData) {
        String extension = resolveInspectionExtension(job);
        String prefix = "inspect_" + job.getJobId() + "_";
        try {
            Path tempDir = Path.of(System.getProperty("java.io.tmpdir"), "edu-audit");
            Files.createDirectories(tempDir);
            Path tempFile = Files.createTempFile(tempDir, prefix, extension);
            Files.write(tempFile, recordingData);
            return tempFile;
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "STT 점검용 임시 파일 생성에 실패했습니다.");
        }
    }

    private String resolveInspectionExtension(AuditJob job) {
        String filename = job.getOriginalFileName();
        if (filename != null) {
            int lastDot = filename.lastIndexOf('.');
            if (lastDot >= 0 && lastDot < filename.length() - 1) {
                return filename.substring(lastDot);
            }
        }
        return ".webm";
    }

    private String buildInspectionPrompt(Long courseId, String transcript, Integer gapRate) {
        Course course = courseId != null ? courseRepository.findById(courseId).orElse(null) : null;
        String syllabusContent = buildInspectionSyllabusContent(course);
        String lectureContent = transcript != null && !transcript.isBlank()
                ? transcript.trim()
                : "(전사 결과 없음)";
        String gapText = gapRate != null ? gapRate + "%" : "산출 전";

        return String.format(
                "강의계획서\n%s\n\n수업 내용\n%s\n\n괴리율\n%s",
                syllabusContent,
                lectureContent,
                gapText
        );
    }

    private String buildInspectionSyllabusContent(Course course) {
        if (course == null) {
            return "연결된 과목 정보가 없습니다.";
        }

        String courseName = course.getName() == null || course.getName().isBlank()
                ? "강좌"
                : course.getName().trim();

        List<String> objectives = course.getLearningObjectivesList().stream()
                .map(this::normalizeObjective)
                .filter(value -> !value.isBlank())
                .toList();

        StringBuilder objectiveLines = new StringBuilder();
        for (int i = 0; i < objectives.size(); i++) {
            if (i > 0) {
                objectiveLines.append('\n');
            }
            objectiveLines
                    .append("- ")
                    .append(objectives.get(i));
        }

        if (!objectives.isEmpty()) {
            return "과목명: " + courseName + "\n학습목표:\n" + objectiveLines;
        }

        String syllabusText = course.getSyllabusText();
        if (syllabusText != null && !syllabusText.isBlank()) {
            return "과목명: " + courseName + "\n강의계획서 원문:\n" + syllabusText.trim();
        }

        return "과목명: " + courseName + "\n학습목표/강의계획서 텍스트가 등록되지 않았습니다.";
    }
}
