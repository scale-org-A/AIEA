package com.eduaudit.be.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class RuntimeConfigServiceTest {

    @Test
    void exposesDemoModeValue() {
        RuntimeConfigService service = new RuntimeConfigService();
        ReflectionTestUtils.setField(service, "demoMode", true);

        assertThat(service.isDemoMode()).isTrue();
    }
}
