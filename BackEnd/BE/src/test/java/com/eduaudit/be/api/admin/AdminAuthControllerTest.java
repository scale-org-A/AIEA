package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.AdminLoginRequest;
import com.eduaudit.be.api.auth.dto.AuthResponse;
import com.eduaudit.be.api.auth.dto.UserResponse;
import com.eduaudit.be.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminAuthControllerTest {

    @Mock
    private AdminAuthService adminAuthService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AdminAuthController controller = new AdminAuthController(adminAuthService);
        this.mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void loginReturnsOk() throws Exception {
        when(adminAuthService.login(any(AdminLoginRequest.class)))
                .thenReturn(new AuthResponse(
                        new UserResponse(10L, "admin@test.com", "관리자", "ADMIN", "APPROVED", null, null, null, null, null, null, null),
                        "access-token",
                        "refresh-token",
                        null
                ));

        mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@test.com",
                                  "password": "Passw0rd!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"));

        verify(adminAuthService).login(any(AdminLoginRequest.class));
    }

    @Test
    void registerEndpointIsNotExposed() throws Exception {
        mockMvc.perform(post("/api/admin/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@test.com",
                                  "password": "Passw0rd!",
                                  "name": "관리자"
                                }
                                """))
                .andExpect(status().isNotFound());
    }
}
