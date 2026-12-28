package com.eduaudit.be.api.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Getter
public class RuntimeConfigService {

    @Value("${app.demo-mode:false}")
    private boolean demoMode;
}
