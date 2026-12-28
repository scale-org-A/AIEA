package com.eduaudit.be.service.qna;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class QnaAiAnswerService {

    private final RestTemplate openAiRestTemplate;

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String openAiBaseUrl;

    @Value("${openai.qna.model:gpt-4.1-mini}")
    private String qnaModel;

    @Value("${openai.qna.temperature:0.2}")
    private double qnaTemperature;

    @Value("${openai.api-key:}")
    private String openAiApiKey;

    @Autowired
    public QnaAiAnswerService(@Qualifier("openAiRestTemplate") RestTemplate openAiRestTemplate) {
        this.openAiRestTemplate = openAiRestTemplate;
    }

    public String generateAnswer(String title, String content, String courseTheme) {
        String safeTitle = title == null ? "질문" : title.trim();
        String safeContent = content == null ? "" : content.trim();
        String safeCourseTheme = StringUtils.hasText(courseTheme) ? courseTheme.trim() : "강좌 테마 정보 없음";

        if (!hasOpenAiApiKey()) {
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 인증 정보가 설정되지 않았습니다.");
        }

        String systemPrompt = """
                너는 한국어 교육 Q&A 도우미다.
                아래 [강좌 테마]를 최우선 기준으로 질문 관련성을 판단한다.
                학생 질문에 대해 다음 원칙을 지켜 답변한다.
                - 사실 기반으로 간결하게 설명한다.
                - 모르면 추측하지 말고 확인이 필요한 지점을 명시한다.
                - 핵심 개념과 실전 적용 팁을 함께 제시한다.
                - 무조건 한국어로 답한다.
                - 질문이 강좌 테마와 명확히 무관하면, 직접 정답을 제공하지 않고 회피 응답을 한다.
                - 회피 응답은 반드시 첫 문장을 아래 문구로 시작한다.
                  "이 질문은 현재 강좌 테마와 관련성이 낮아 답변을 보류할게요."
                - 회피 시에는 강좌 테마 안에서 다시 물어볼 만한 질문 예시를 2개 제안한다.
                """;

        String userPrompt = """
                아래 학생 질문에 답변해 주세요.

                [강좌 테마]
                %s
                                
                [질문 제목]
                %s
                                
                [질문 내용]
                %s
                                
                출력 형식:
                - 테마 관련 질문일 때:
                  1) 핵심 답변 (2~4문장)
                  2) 이유/배경
                  3) 다음 학습 제안
                - 테마 무관 질문일 때:
                  1) 회피 문장(고정 시작 문구 준수)
                  2) 강좌 관련 질문 예시 2개
                """.formatted(safeCourseTheme, safeTitle, safeContent);

        return callOpenAi(systemPrompt, userPrompt);
    }

    private String callOpenAi(String systemPrompt, String userPrompt) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", qnaModel);
        requestBody.put("instructions", systemPrompt);
        requestBody.put("input", userPrompt);
        requestBody.put("temperature", qnaTemperature);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

        try {
            JsonNode response = openAiRestTemplate.postForObject(
                    openAiBaseUrl + "/responses",
                    requestEntity,
                    JsonNode.class
            );
            if (response == null) {
                throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "AI 응답이 비어있습니다.");
            }

            String answer = extractAnswerText(response);
            if (answer.isBlank()) {
                throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "AI 응답 텍스트가 비어있습니다.");
            }
            return answer;
        } catch (HttpStatusCodeException e) {
            log.error("OpenAI QnA API call failed with status {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString(), e);
            throw toOpenAiAppException(e);
        } catch (RestClientException e) {
            log.error("OpenAI QnA API call failed", e);
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "AI 답변 생성에 실패했습니다.");
        }
    }

    private String extractAnswerText(JsonNode response) {
        String outputText = response.path("output_text").asText("");
        if (StringUtils.hasText(outputText)) {
            return outputText.trim();
        }

        JsonNode outputs = response.path("output");
        if (!outputs.isArray()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (JsonNode output : outputs) {
            JsonNode contents = output.path("content");
            if (!contents.isArray()) {
                continue;
            }
            for (JsonNode content : contents) {
                String text = content.path("text").asText("");
                if (!StringUtils.hasText(text)) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(text.trim());
            }
        }
        return sb.toString().trim();
    }

    private AppException toOpenAiAppException(HttpStatusCodeException e) {
        int statusCode = e.getStatusCode().value();
        if (statusCode == 401 || statusCode == 403) {
            return new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 인증에 실패했습니다.");
        }
        if (statusCode == 429) {
            return new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 요청 한도를 초과했습니다. 잠시 후 다시 시도해 주세요.");
        }
        if (statusCode >= 500) {
            return new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 서비스가 일시적으로 불안정합니다.");
        }
        return new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "AI 답변 생성에 실패했습니다.");
    }

    private boolean hasOpenAiApiKey() {
        return StringUtils.hasText(normalizeKey(openAiApiKey))
                || StringUtils.hasText(normalizeKey(System.getenv("OPENAI_API_KEY")));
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
