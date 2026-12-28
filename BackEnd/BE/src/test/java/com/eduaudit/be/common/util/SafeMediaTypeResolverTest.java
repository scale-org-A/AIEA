package com.eduaudit.be.common.util;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

class SafeMediaTypeResolverTest {

    @Test
    void normalizesCodecMediaTypeToBaseVideoType() {
        String normalized = SafeMediaTypeResolver.normalize("video/webm;codecs=vp9,opus", "application/octet-stream");

        assertThat(normalized).isEqualTo("video/webm");
    }

    @Test
    void keepsValidMediaTypeWhenAlreadyParsable() {
        String normalized = SafeMediaTypeResolver.normalize(MediaType.APPLICATION_PDF_VALUE, "application/octet-stream");

        assertThat(normalized).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
    }

    @Test
    void fallsBackWhenMediaTypeIsBlankOrInvalid() {
        String normalized = SafeMediaTypeResolver.normalize("not-a-media-type", MediaType.APPLICATION_OCTET_STREAM_VALUE);

        assertThat(normalized).isEqualTo(MediaType.APPLICATION_OCTET_STREAM_VALUE);
    }
}
