package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorCourseResponse;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InstructorCourseControllerTest {

    @Mock
    private InstructorCourseService instructorCourseService;

    private MockMvc mockMvc;
    private UsernamePasswordAuthenticationToken authentication;

    @BeforeEach
    void setUp() {
        InstructorCourseController controller = new InstructorCourseController(instructorCourseService);
        UserDetails userDetails = User.withUsername("7")
                .password("password")
                .authorities("ROLE_INSTRUCTOR")
                .build();
        authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
        this.mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createCourseWithMultipartAndSyllabusTextReturnsCreated() throws Exception {
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.pdf",
                "application/pdf",
                "%PDF-1.4".getBytes()
        );
        when(instructorCourseService.createCourse(eq(7L), eq("자료구조"), any(MultipartFile.class), eq("학습목표")))
                .thenReturn(new InstructorCourseResponse(
                        10L,
                        "AB12CD34",
                        "자료구조",
                        List.of("그래프 알고리즘 이해"),
                        LocalDateTime.of(2026, 4, 13, 1, 30)
                ));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        mockMvc.perform(multipart("/api/instructor/courses")
                        .file(syllabusFile)
                        .param("name", "자료구조")
                        .param("syllabusText", "학습목표")
                        .principal(authentication))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.courseCode").value("AB12CD34"))
                .andExpect(jsonPath("$.data.name").value("자료구조"));

        verify(instructorCourseService).createCourse(eq(7L), eq("자료구조"), any(MultipartFile.class), eq("학습목표"));
    }

    @Test
    void createCourseWithoutSyllabusTextStillReturnsCreated() throws Exception {
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.pdf",
                "application/pdf",
                "%PDF-1.4".getBytes()
        );
        when(instructorCourseService.createCourse(eq(7L), eq("자료구조"), any(MultipartFile.class), isNull()))
                .thenReturn(new InstructorCourseResponse(
                        11L,
                        "CD34EF56",
                        "자료구조",
                        List.of(),
                        LocalDateTime.of(2026, 4, 13, 1, 45)
                ));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        mockMvc.perform(multipart("/api/instructor/courses")
                        .file(syllabusFile)
                        .param("name", "자료구조")
                        .principal(authentication))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.courseCode").value("CD34EF56"))
                .andExpect(jsonPath("$.data.learningObjectives").isArray());

        verify(instructorCourseService).createCourse(eq(7L), eq("자료구조"), any(MultipartFile.class), isNull());
    }

    @Test
    void createCourseWithoutFileReturnsBadRequest() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(authentication);

        mockMvc.perform(multipart("/api/instructor/courses")
                        .param("name", "자료구조")
                        .principal(authentication))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name()))
                .andExpect(jsonPath("$.error.message").value("syllabusFile은 필수입니다."));

        verifyNoInteractions(instructorCourseService);
    }

    @Test
    void createCourseWithNonNumericPrincipalReturnsBadRequest() throws Exception {
        UserDetails invalidUserDetails = User.withUsername("instructor@test.com")
                .password("password")
                .authorities("ROLE_INSTRUCTOR")
                .build();
        UsernamePasswordAuthenticationToken invalidAuthentication = new UsernamePasswordAuthenticationToken(
                invalidUserDetails,
                null,
                invalidUserDetails.getAuthorities()
        );
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.pdf",
                "application/pdf",
                "%PDF-1.4".getBytes()
        );
        SecurityContextHolder.getContext().setAuthentication(invalidAuthentication);

        mockMvc.perform(multipart("/api/instructor/courses")
                        .file(syllabusFile)
                        .param("name", "자료구조")
                        .principal(invalidAuthentication))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name()))
                .andExpect(jsonPath("$.error.message").value("인증 정보가 올바르지 않습니다."));

        verifyNoInteractions(instructorCourseService);
    }
}
