package com.eduaudit.be.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

@Configuration
public class OpenAiConfig {

    @Value("${openai.api-key:}")
    private String apiKey;

    @Bean(name = "openAiRestTemplate")
    public RestTemplate openAiRestTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getInterceptors().add((request, body, execution) -> {
            String resolvedApiKey = resolveApiKey();
            if (StringUtils.hasText(resolvedApiKey)) {
                request.getHeaders().setBearerAuth(resolvedApiKey);
            }
            return execution.execute(request, body);
        });
        return restTemplate;
    }

    private String resolveApiKey() {
        String resolved = normalizeKey(apiKey);
        if (StringUtils.hasText(resolved)) {
            return resolved;
        }
        return normalizeKey(System.getenv("OPENAI_API_KEY"));
    }

    private String normalizeKey(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
            return trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed;
    }
}
