package com.eduaudit.be.service.audit;

import com.eduaudit.be.service.prompt.AuditPromptBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComplianceServiceTest {

    @Mock
    private RestTemplate openAiRestTemplate;

    @Mock
    private AuditPromptBuilder auditPromptBuilder;

    private ComplianceService complianceService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        complianceService = new ComplianceService(openAiRestTemplate, auditPromptBuilder, objectMapper);
        ReflectionTestUtils.setField(complianceService, "openAiBaseUrl", "https://api.openai.com/v1");
        ReflectionTestUtils.setField(complianceService, "complianceModel", "gpt-4.1-mini");
        ReflectionTestUtils.setField(complianceService, "complianceTemperature", 0.1d);
        ReflectionTestUtils.setField(complianceService, "openAiApiKey", "sk-test");
    }

    @Test
    void auditTranscriptSanitizesUnreadableTopicsAndSummary() throws Exception {
        when(auditPromptBuilder.buildSystemPrompt()).thenReturn("system");
        when(auditPromptBuilder.buildUserPrompt(anyString(), anyString())).thenReturn("user");

        String payload = """
                {
                  "compliance": "PARTIAL",
                  "overallScore": 65,
                  "checklist": [
                    {
                      "topic": ",B o CX { \\" ,CX a% * V# AX a",
                      "found": true,
                      "evidence": "핵심 개념은 간단히 다뤘습니다.",
                      "score": 55
                    },
                    {
                      "topic": "자료구조 개요",
                      "found": true,
                      "evidence": "자료구조의 필요성과 종류를 설명했습니다.",
                      "score": 82
                    }
                  ],
                  "missingTopics": [",B o CX {", "연결 리스트", "연결 리스트"],
                  "recommendations": ["연결 리스트 예제를 보강하세요."],
                  "summary": ",B o CX {"
                }
                """;
        JsonNode response = objectMapper.createObjectNode().put("output_text", payload);

        when(openAiRestTemplate.postForObject(
                eq("https://api.openai.com/v1/responses"),
                any(),
                eq(JsonNode.class)
        )).thenReturn(response);

        String result = complianceService.auditTranscript("전사본", "가이드라인");
        JsonNode parsed = objectMapper.readTree(result);

        assertThat(parsed.path("checklist")).hasSize(1);
        assertThat(parsed.path("checklist").get(0).path("topic").asText()).isEqualTo("자료구조 개요");
        assertThat(parsed.path("missingTopics")).hasSize(1);
        assertThat(parsed.path("missingTopics").get(0).asText()).isEqualTo("연결 리스트");
        assertThat(parsed.path("recommendations")).hasSize(1);
        assertThat(parsed.path("summary").isNull()).isTrue();
    }

    @Test
    void auditTranscriptRetriesWhenSanitizedPayloadIsUnusable() throws Exception {
        when(auditPromptBuilder.buildSystemPrompt()).thenReturn("system");
        when(auditPromptBuilder.buildUserPrompt(anyString(), anyString())).thenReturn("user");

        String unusablePayload = """
                {
                  "compliance": "UNKNOWN",
                  "overallScore": 40,
                  "checklist": [
                    {
                      "topic": ",B o CX {",
                      "found": true,
                      "evidence": ",B o CX {",
                      "score": 50
                    }
                  ],
                  "missingTopics": [],
                  "recommendations": [],
                  "summary": ",B o CX {"
                }
                """;
        String validPayload = """
                {
                  "compliance": "FAIL",
                  "overallScore": 42,
                  "checklist": [
                    {
                      "topic": "그래프 탐색",
                      "found": false,
                      "evidence": null,
                      "score": 30
                    }
                  ],
                  "missingTopics": ["그래프 탐색"],
                  "recommendations": ["핵심 개념 설명을 보강하세요."],
                  "summary": "그래프 탐색 주제가 충분히 다뤄지지 않았습니다."
                }
                """;
        JsonNode unusableResponse = objectMapper.createObjectNode().put("output_text", unusablePayload);
        JsonNode validResponse = objectMapper.createObjectNode().put("output_text", validPayload);

        when(openAiRestTemplate.postForObject(
                eq("https://api.openai.com/v1/responses"),
                any(),
                eq(JsonNode.class)
        )).thenReturn(unusableResponse, validResponse);

        String result = complianceService.auditTranscript("전사본", "가이드라인");
        JsonNode parsed = objectMapper.readTree(result);

        assertThat(parsed.path("checklist")).hasSize(1);
        assertThat(parsed.path("checklist").get(0).path("topic").asText()).isEqualTo("그래프 탐색");
        assertThat(parsed.path("compliance").asText()).isEqualTo("FAIL");
        verify(openAiRestTemplate, times(2))
                .postForObject(eq("https://api.openai.com/v1/responses"), any(), eq(JsonNode.class));
    }
}
