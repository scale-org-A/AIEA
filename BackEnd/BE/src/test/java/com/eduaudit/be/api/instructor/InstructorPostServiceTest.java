package com.eduaudit.be.api.instructor;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.common.util.FileValidator;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.guideline.GuidelineRepository;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import com.eduaudit.be.service.alignment.LearningObjectiveAlignmentResult;
import com.eduaudit.be.service.alignment.LearningObjectiveAlignmentService;
import com.eduaudit.be.service.audit.AuditOrchestrator;
import com.eduaudit.be.service.audit.ComplianceService;
import com.eduaudit.be.service.audit.FileService;
import com.eduaudit.be.service.audit.SttService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InstructorPostServiceTest {

    @Mock
    private FileValidator fileValidator;
    @Mock
    private AuditJobRepository auditJobRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private GuidelineRepository guidelineRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditOrchestrator auditOrchestrator;
    @Mock
    private ComplianceService complianceService;
    @Mock
    private LearningObjectiveAlignmentService learningObjectiveAlignmentService;
    @Mock
    private SttService sttService;
    @Mock
    private FileService fileService;
    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private InstructorPostService instructorPostService;

    @Test
    void getPostDetailRejectsNonOwner() {
        User owner = buildInstructor(21L, "owner@test.com");
        AuditJob post = AuditJob.builder()
                .id(301L)
                .user(owner)
                .title("1주차")
                .postContent("내용")
                .courseId(88L)
                .build();

        when(auditJobRepository.findById(301L)).thenReturn(Optional.of(post));

        assertThatThrownBy(() -> instructorPostService.getPostDetail(22L, 301L))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.JOB_ACCESS_DENIED);
    }

    @Test
    void createPostRejectsCourseOwnedByAnotherInstructor() {
        User actor = buildInstructor(11L, "actor@test.com");
        User owner = buildInstructor(12L, "owner@test.com");
        Course otherInstructorsCourse = Course.builder()
                .id(99L)
                .courseCode("AB12CD34")
                .name("알고리즘")
                .instructor(owner)
                .learningObjectives("")
                .build();
        MockMultipartFile recordingFile = new MockMultipartFile(
                "recordingFile",
                "lecture.webm",
                "video/webm",
                "dummy-video-data".getBytes()
        );

        when(userRepository.findById(11L)).thenReturn(Optional.of(actor));
        when(courseRepository.findById(99L)).thenReturn(Optional.of(otherInstructorsCourse));

        assertThatThrownBy(() -> instructorPostService.createPost(
                11L, "3주차", "강의 내용", 99L, recordingFile
        ))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.COURSE_ACCESS_DENIED);

        verify(auditJobRepository, never()).save(any(AuditJob.class));
        verify(auditOrchestrator, never()).processAuditJob(any(), any(), any());
    }

    @Test
    void recalculateGapRateRecomputesAndReturnsLatestGapRate() {
        User owner = buildInstructor(21L, "owner@test.com");
        AuditJob post = AuditJob.builder()
                .id(301L)
                .jobId("job-301")
                .user(owner)
                .title("1주차")
                .postContent("내용")
                .courseId(88L)
                .recordingData("audio".getBytes())
                .originalFileName("lecture.webm")
                .build();
        Course course = Course.builder()
                .id(88L)
                .courseCode("AB12CD34")
                .name("알고리즘")
                .instructor(owner)
                .learningObjectives("탐색 알고리즘")
                .syllabusText("강의계획서 원문")
                .build();

        when(auditJobRepository.findById(301L)).thenReturn(Optional.of(post));
        when(courseRepository.findById(88L)).thenReturn(Optional.of(course));
        when(sttService.transcribeWithAttemptInfo(any(), anyString()))
                .thenReturn(new SttService.TranscribeResult("전사 결과", 1, 3));
        ObjectNode auditNode = new ObjectMapper().createObjectNode();
        auditNode.put("compliance", "PASS");
        auditNode.put("overallScore", 82);
        ArrayNode checklistNode = auditNode.putArray("checklist");
        checklistNode.addObject()
                .put("topic", "탐색 알고리즘")
                .put("found", true)
                .put("evidence", "탐색 알고리즘을 설명합니다.")
                .put("score", 90);
        auditNode.putArray("missingTopics").add("그래프 탐색");
        auditNode.putArray("recommendations").add("추가 예제를 제공하세요.");
        auditNode.put("summary", "핵심 개념은 다뤘으나 실습 보강이 필요합니다.");

        when(complianceService.auditTranscript(anyString(), anyString()))
                .thenReturn(auditNode.toString());
        when(objectMapper.readTree(anyString())).thenReturn(auditNode);
        when(auditJobRepository.save(any(AuditJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = instructorPostService.recalculateGapRate(21L, 301L);

        assertThat(response.gapRate()).isEqualTo(18);
        assertThat(response.lecturePrompt()).contains("전사 결과");
        assertThat(response.lecturePrompt()).contains("탐색 알고리즘");
        assertThat(response.lecturePrompt()).doesNotContain("강의계획서 원문");
        assertThat(response.compliance()).isEqualTo("PASS");
        assertThat(response.overallScore()).isEqualTo(82);
        assertThat(response.checklist()).hasSize(1);
        assertThat(response.checklist().get(0).topic()).isEqualTo("탐색 알고리즘");
        assertThat(response.checklist().get(0).found()).isTrue();
        assertThat(response.checklist().get(0).evidence()).isEqualTo("탐색 알고리즘을 설명합니다.");
        assertThat(response.checklist().get(0).score()).isEqualTo(90);
        assertThat(response.missingTopics()).containsExactly("그래프 탐색");
        assertThat(response.recommendations()).containsExactly("추가 예제를 제공하세요.");
        assertThat(response.summary()).isEqualTo("핵심 개념은 다뤘으나 실습 보강이 필요합니다.");
        assertThat(response.debug()).isNotNull();
        assertThat(response.debug().guidelineContentSnapshot()).contains("강의계획서 기반");
        assertThat(response.debug().guidelineContentLength()).isNotNull();
        assertThat(response.debug().rawAuditResultSnapshot()).contains("\"overallScore\":82");
        assertThat(response.debug().rawAuditResultLength()).isNotNull();
        verify(auditJobRepository).save(any(AuditJob.class));
        verify(fileService).cleanupFile(any());
    }

    @Test
    void recalculateGapRateReturnsEvidenceFallbackWhenAuditResultIsInvalid() {
        User owner = buildInstructor(21L, "owner@test.com");
        AuditJob post = AuditJob.builder()
                .id(301L)
                .jobId("job-301")
                .user(owner)
                .title("1주차")
                .postContent("내용")
                .courseId(88L)
                .recordingData("audio".getBytes())
                .originalFileName("lecture.webm")
                .build();
        Course course = Course.builder()
                .id(88L)
                .courseCode("AB12CD34")
                .name("알고리즘")
                .instructor(owner)
                .learningObjectives("탐색 알고리즘")
                .build();

        when(auditJobRepository.findById(301L)).thenReturn(Optional.of(post));
        when(courseRepository.findById(88L)).thenReturn(Optional.of(course));
        when(sttService.transcribeWithAttemptInfo(any(), anyString()))
                .thenReturn(new SttService.TranscribeResult("전사 결과", 1, 3));
        when(complianceService.auditTranscript(anyString(), anyString()))
                .thenReturn("not-json");
        when(objectMapper.readTree(anyString())).thenThrow(new IllegalArgumentException("invalid json"));
        when(auditJobRepository.save(any(AuditJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = instructorPostService.recalculateGapRate(21L, 301L);

        assertThat(response.gapRate()).isNull();
        assertThat(response.lecturePrompt()).contains("전사 결과");
        assertThat(response.compliance()).isNull();
        assertThat(response.overallScore()).isNull();
        assertThat(response.checklist()).isEmpty();
        assertThat(response.missingTopics()).isEmpty();
        assertThat(response.recommendations()).isEmpty();
        assertThat(response.summary()).isNull();
        assertThat(response.debug()).isNotNull();
        assertThat(response.debug().rawAuditResultSnapshot()).isEqualTo("not-json");
        assertThat(response.debug().rawAuditResultLength()).isEqualTo(8);
        verify(auditJobRepository).save(any(AuditJob.class));
        verify(fileService).cleanupFile(any());
    }

    @Test
    void recalculateGapRateSanitizesUnrelatedMissingTopicsFromAuditResult() {
        User owner = buildInstructor(21L, "owner@test.com");
        AuditJob post = AuditJob.builder()
                .id(301L)
                .jobId("job-301")
                .user(owner)
                .title("1주차")
                .postContent("내용")
                .courseId(88L)
                .recordingData("audio".getBytes())
                .originalFileName("lecture.webm")
                .build();
        Course course = Course.builder()
                .id(88L)
                .courseCode("AB12CD34")
                .name("알고리즘")
                .instructor(owner)
                .learningObjectives("탐색 알고리즘")
                .build();

        ObjectNode auditNode = new ObjectMapper().createObjectNode();
        auditNode.put("compliance", "PARTIAL");
        auditNode.put("overallScore", 60);
        ArrayNode checklistNode = auditNode.putArray("checklist");
        checklistNode.addObject()
                .put("topic", "자료구조")
                .put("found", false)
                .putNull("evidence")
                .put("score", 0);
        auditNode.putArray("missingTopics").add("러시아 언어");
        auditNode.putArray("recommendations").add("자료구조 복습이 필요합니다.");
        auditNode.put("summary", "자료구조 설명이 누락되었습니다.");

        when(auditJobRepository.findById(301L)).thenReturn(Optional.of(post));
        when(courseRepository.findById(88L)).thenReturn(Optional.of(course));
        when(sttService.transcribeWithAttemptInfo(any(), anyString()))
                .thenReturn(new SttService.TranscribeResult("전사 결과", 1, 3));
        when(complianceService.auditTranscript(anyString(), anyString()))
                .thenReturn(auditNode.toString());
        when(objectMapper.readTree(anyString())).thenReturn(auditNode);
        when(auditJobRepository.save(any(AuditJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = instructorPostService.recalculateGapRate(21L, 301L);

        assertThat(response.missingTopics()).containsExactly("자료구조");
        verify(auditJobRepository).save(any(AuditJob.class));
        verify(fileService).cleanupFile(any());
    }

    @Test
    void recalculateGapRateFiltersGarbledChecklistTopicsAndFallsBackToReadableUnresolvedTopic() {
        User owner = buildInstructor(21L, "owner@test.com");
        AuditJob post = AuditJob.builder()
                .id(301L)
                .jobId("job-301")
                .user(owner)
                .title("1주차")
                .postContent("내용")
                .courseId(88L)
                .recordingData("audio".getBytes())
                .originalFileName("lecture.webm")
                .build();
        Course course = Course.builder()
                .id(88L)
                .courseCode("AB12CD34")
                .name("알고리즘")
                .instructor(owner)
                .learningObjectives("탐색 알고리즘")
                .build();

        ObjectNode auditNode = new ObjectMapper().createObjectNode();
        auditNode.put("compliance", "FAIL");
        auditNode.put("overallScore", 40);
        ArrayNode checklistNode = auditNode.putArray("checklist");
        checklistNode.addObject()
                .put("topic", ",B o CX { \",CX a% * V# AX a 6#lA\u060A")
                .put("found", false)
                .putNull("evidence")
                .put("score", 0);
        checklistNode.addObject()
                .put("topic", "자료구조")
                .put("found", false)
                .put("evidence", "자료구조를 설명합니다.")
                .put("score", 60);
        auditNode.putArray("missingTopics").add("R JQ b( QJ D) R JY r( Q* TD R");
        auditNode.putArray("recommendations").add("추가 연습이 필요합니다.");
        auditNode.put("summary", "자료구조 설명이 부족합니다.");

        when(auditJobRepository.findById(301L)).thenReturn(Optional.of(post));
        when(courseRepository.findById(88L)).thenReturn(Optional.of(course));
        when(sttService.transcribeWithAttemptInfo(any(), anyString()))
                .thenReturn(new SttService.TranscribeResult("전사 결과", 1, 3));
        when(complianceService.auditTranscript(anyString(), anyString()))
                .thenReturn(auditNode.toString());
        when(objectMapper.readTree(anyString())).thenReturn(auditNode);
        when(auditJobRepository.save(any(AuditJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = instructorPostService.recalculateGapRate(21L, 301L);

        assertThat(response.checklist()).hasSize(1);
        assertThat(response.checklist().get(0).topic()).isEqualTo("자료구조");
        assertThat(response.missingTopics()).containsExactly("자료구조");
        assertThat(response.gapRate()).isEqualTo(60);
        verify(auditJobRepository).save(any(AuditJob.class));
        verify(fileService).cleanupFile(any());
    }

    @Test
    void recalculateGapRateStoresSanitizedAndTruncatedDebugSnapshots() {
        User owner = buildInstructor(21L, "owner@test.com");
        AuditJob post = AuditJob.builder()
                .id(301L)
                .jobId("job-301")
                .user(owner)
                .title("1주차")
                .postContent("내용")
                .courseId(88L)
                .recordingData("audio".getBytes())
                .originalFileName("lecture.webm")
                .build();
        Course course = Course.builder()
                .id(88L)
                .courseCode("AB12CD34")
                .name("알고리즘")
                .instructor(owner)
                .learningObjectives("")
                .syllabusText("강의계획서 원문\u0000\n추가 설명\u0007")
                .build();

        ObjectNode auditNode = new ObjectMapper().createObjectNode();
        auditNode.put("compliance", "PASS");
        auditNode.put("overallScore", 75);
        auditNode.putArray("checklist");

        String longPayload = "a".repeat(21_000);
        String rawAuditResult = "{\"compliance\":\"PASS\",\"overallScore\":75,\"summary\":\"" + longPayload + "\"}\u0001";

        when(auditJobRepository.findById(301L)).thenReturn(Optional.of(post));
        when(courseRepository.findById(88L)).thenReturn(Optional.of(course));
        when(sttService.transcribeWithAttemptInfo(any(), anyString()))
                .thenReturn(new SttService.TranscribeResult("전사 결과", 1, 3));
        when(complianceService.auditTranscript(anyString(), anyString()))
                .thenReturn(rawAuditResult);
        when(objectMapper.readTree(anyString())).thenReturn(auditNode);
        when(auditJobRepository.save(any(AuditJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = instructorPostService.recalculateGapRate(21L, 301L);

        assertThat(response.debug()).isNotNull();
        assertThat(response.lecturePrompt()).contains("강의계획서 원문");
        assertThat(response.debug().guidelineContentSnapshot()).contains("강의계획서 원문");
        assertThat(response.debug().guidelineContentSnapshot()).doesNotContain("\u0000").doesNotContain("\u0007");
        assertThat(response.debug().rawAuditResultSnapshot()).doesNotContain("\u0001");
        assertThat(response.debug().rawAuditResultLength()).isLessThanOrEqualTo(20_000);
        verify(auditJobRepository).save(any(AuditJob.class));
        verify(fileService).cleanupFile(any());
    }

    private User buildInstructor(Long id, String email) {
        return User.builder()
                .id(id)
                .email(email)
                .password("encoded")
                .name("강사")
                .role(UserRole.INSTRUCTOR)
                .approvalStatus(ApprovalStatus.APPROVED)
                .build();
    }
}
