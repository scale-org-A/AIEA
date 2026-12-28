package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.TeacherApprovalActionResponse;
import com.eduaudit.be.api.admin.dto.TeacherApprovalListResponse;
import com.eduaudit.be.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminTeacherApprovalControllerTest {

    @Mock
    private AdminTeacherApprovalService adminTeacherApprovalService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AdminTeacherApprovalController controller = new AdminTeacherApprovalController(adminTeacherApprovalService);
        this.mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getPendingTeachersReturnsOk() throws Exception {
        when(adminTeacherApprovalService.getPendingTeachers())
                .thenReturn(new TeacherApprovalListResponse(List.of()));

        mockMvc.perform(get("/api/admin/teachers/pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(adminTeacherApprovalService).getPendingTeachers();
    }

    @Test
    void processTeacherApprovalWithPatchContractReturnsOk() throws Exception {
        when(adminTeacherApprovalService.processTeacherApproval(10L, "APPROVE"))
                .thenReturn(new TeacherApprovalActionResponse(10L, "APPROVED", "강사 계정이 승인되었습니다."));

        mockMvc.perform(patch("/api/admin/teachers/approval")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "teacherId": 10,
                                  "action": "APPROVE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.teacherId").value(10))
                .andExpect(jsonPath("$.data.approvalStatus").value("APPROVED"));

        verify(adminTeacherApprovalService).processTeacherApproval(10L, "APPROVE");
    }
}
