package com.eduaudit.be.service.audit;

import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.guideline.GuidelineRepository;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.job.JobStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditOrchestratorTest {

    @Mock
    private AuditJobRepository auditJobRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private GuidelineRepository guidelineRepository;
    @Mock
    private SttService sttService;
    @Mock
    private ComplianceService complianceService;
    @Mock
    private FileService fileService;

    @InjectMocks
    private AuditOrchestrator auditOrchestrator;

    @Test
    void processAuditJobUsesSyllabusTextWhenLearningObjectivesAreMissing() throws Exception {
        AuditJob job = AuditJob.builder()
                .id(101L)
                .jobId("job-101")
                .courseId(77L)
                .build();
        Course course = Course.builder()
                .id(77L)
                .courseCode("AB12CD34")
                .name("알고리즘")
                .learningObjectives("")
                .syllabusText("강의계획서 원문")
                .build();
        Path tempFile = Files.createTempFile("audit-orchestrator", ".webm");
        Files.writeString(tempFile, "audio");

        try {
            when(auditJobRepository.findByJobId("job-101")).thenReturn(Optional.of(job));
            when(auditJobRepository.save(any(AuditJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(courseRepository.findById(77L)).thenReturn(Optional.of(course));
            when(sttService.transcribe(eq(tempFile), eq("job-101"))).thenReturn("전사 결과");
            when(complianceService.auditTranscript(eq("전사 결과"), anyString())).thenAnswer(invocation -> {
                String guidelineContent = invocation.getArgument(1, String.class);
                assertThat(guidelineContent).contains("강의계획서 원문");
                assertThat(guidelineContent).doesNotContain("주차별");
                return "{\"compliance\":\"PASS\",\"overallScore\":88,\"checklist\":[],\"missingTopics\":[],\"recommendations\":[],\"summary\":\"ok\"}";
            });

            auditOrchestrator.processAuditJob("job-101", tempFile, null);

            assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
            assertThat(job.getDebugGuidelineContent()).contains("강의계획서 원문");
            assertThat(job.getAuditResult()).contains("\"overallScore\":88");
            verify(fileService).cleanupFiles(any());
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
