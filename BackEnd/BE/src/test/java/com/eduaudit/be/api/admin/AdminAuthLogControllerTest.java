package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.AuthAuditLogItem;
import com.eduaudit.be.api.admin.dto.AuthAuditLogListResponse;
import com.eduaudit.be.api.job.dto.PaginationInfo;
import com.eduaudit.be.common.exception.GlobalExceptionHandler;
import com.eduaudit.be.domain.authlog.AuthAuditOutcome;
import com.eduaudit.be.domain.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminAuthLogControllerTest {

    @Mock
    private AdminAuthLogService adminAuthLogService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AdminAuthLogController controller = new AdminAuthLogController(adminAuthLogService);
        this.mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAuthLogsReturnsOk() throws Exception {
        AuthAuditLogListResponse response = new AuthAuditLogListResponse(
                List.of(new AuthAuditLogItem(
                        1L,
                        "AUTH_LOGIN_SUCCESS",
                        "SUCCESS",
                        "STUDENT",
                        10L,
                        null,
                        "hashed-email",
                        "127.0.0.1",
                        "Mozilla",
                        "POST /api/auth/login",
                        "req-1",
                        LocalDateTime.of(2026, 4, 11, 10, 0)
                )),
                new PaginationInfo(0, 20, 1, 1)
        );
        when(adminAuthLogService.getAuthLogs(
                UserRole.INSTRUCTOR,
                AuthAuditOutcome.SUCCESS,
                "AUTH_LOGIN_SUCCESS",
                null,
                null,
                null,
                null,
                0,
                20
        ))
                .thenReturn(response);

        mockMvc.perform(get("/api/admin/auth-logs")
                        .param("role", "teacher")
                        .param("outcome", "success")
                        .param("eventName", "AUTH_LOGIN_SUCCESS")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.logs[0].actorRole").value("STUDENT"))
                .andExpect(jsonPath("$.data.pagination.total").value(1));

        verify(adminAuthLogService).getAuthLogs(
                UserRole.INSTRUCTOR,
                AuthAuditOutcome.SUCCESS,
                "AUTH_LOGIN_SUCCESS",
                null,
                null,
                null,
                null,
                0,
                20
        );
    }

    @Test
    void getAuthLogsWithInvalidRoleReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/admin/auth-logs").param("role", "invalid-role"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }
}
