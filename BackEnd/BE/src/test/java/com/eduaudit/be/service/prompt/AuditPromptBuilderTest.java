package com.eduaudit.be.service.prompt;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuditPromptBuilderTest {

    private final AuditPromptBuilder auditPromptBuilder = new AuditPromptBuilder();

    @Test
    void buildSystemPromptIncludesTopicHardeningRules() {
        String prompt = auditPromptBuilder.buildSystemPrompt();

        assertThat(prompt).contains("깨진 텍스트");
        assertThat(prompt).contains("무의미 토큰");
        assertThat(prompt).contains("checklist[].topic");
        assertThat(prompt).contains("불명확한 `missingTopics`/`recommendations`는 빈 배열(`[]`)");
        assertThat(prompt).contains("summary: null");
    }

    @Test
    void buildUserPromptIncludesPromptVersionAndInputs() {
        String userPrompt = auditPromptBuilder.buildUserPrompt("가이드라인 본문", "전사본 본문");

        assertThat(userPrompt).contains("가이드라인 본문");
        assertThat(userPrompt).contains("전사본 본문");
        assertThat(userPrompt).contains(PromptVersion.CURRENT_VERSION);
    }
}
