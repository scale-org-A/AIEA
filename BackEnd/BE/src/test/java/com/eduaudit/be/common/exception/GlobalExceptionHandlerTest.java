package com.eduaudit.be.common.exception;

import com.eduaudit.be.common.dto.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleMissingPartReturnsBadRequestWithFriendlyMessage() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleMissingPart(
                new MissingServletRequestPartException("syllabusFile")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().error()).isEqualTo(
                new ApiResponse.ErrorDetail("VALIDATION_ERROR", "syllabusFile은 필수입니다.")
        );
    }

    @Test
    void handleMultipartExceptionReturnsBadRequest() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleMultipartException(
                new MultipartException("boundary missing")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().error()).isEqualTo(
                new ApiResponse.ErrorDetail("VALIDATION_ERROR", "멀티파트 요청 형식이 올바르지 않습니다.")
        );
    }
}
