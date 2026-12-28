package com.eduaudit.be.service.audit;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.service.prompt.AuditPromptBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.NullNode;
import tools.jackson.databind.node.ObjectNode;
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
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class ComplianceService {

    private final RestTemplate openAiRestTemplate;
    private final AuditPromptBuilder auditPromptBuilder;
    private final ObjectMapper objectMapper;

    @Autowired
    public ComplianceService(
            @Qualifier("openAiRestTemplate") RestTemplate openAiRestTemplate,
            AuditPromptBuilder auditPromptBuilder,
            ObjectMapper objectMapper) {
        this.openAiRestTemplate = openAiRestTemplate;
        this.auditPromptBuilder = auditPromptBuilder;
        this.objectMapper = objectMapper;
    }

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String openAiBaseUrl;

    @Value("${openai.compliance.model:gpt-4.1-mini}")
    private String complianceModel;

    @Value("${openai.compliance.temperature:0.1}")
    private double complianceTemperature;

    @Value("${openai.api-key:}")
    private String openAiApiKey;

    private static final int MAX_RETRIES = 2;

    /**
     * OpenAI로 교육과정 준수 감사 수행. JSON 파싱 실패 시 최대 2회 재시도.
     */
    public String auditTranscript(String transcript, String guidelineContent) {
        if (!hasOpenAiApiKey()) {
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 인증 정보가 설정되지 않았습니다.");
        }

        String systemPrompt = auditPromptBuilder.buildSystemPrompt();
        String userPrompt = auditPromptBuilder.buildUserPrompt(guidelineContent, transcript);

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                String raw = callOpenAi(systemPrompt, userPrompt);
                String normalized = normalizeJsonPayload(raw);
                String sanitized = sanitizeAuditPayload(normalized);
                // JSON 유효성 최종 검증
                objectMapper.readTree(sanitized);
                return sanitized;
            } catch (Exception e) {
                if (attempt == MAX_RETRIES) {
                    log.error("OpenAI compliance audit failed after {} retries", MAX_RETRIES, e);
                    throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "감사 분석 중 오류가 발생했습니다.");
                }
                long backoffMs = (long) Math.pow(2, attempt) * 1000L;
                log.warn("OpenAI compliance attempt {} failed, retrying in {}ms: {}", attempt + 1, backoffMs, e.getMessage());
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR);
                }
            }
        }
        throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR);
    }

    private String callOpenAi(String systemPrompt, String userPrompt) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", complianceModel);
        requestBody.put("instructions", systemPrompt);
        requestBody.put("input", userPrompt);
        requestBody.put("temperature", complianceTemperature);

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
                throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 응답이 비어있습니다.");
            }

            String text = extractResponseText(response);
            if (text.isBlank()) {
                throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 응답 텍스트가 비어있습니다.");
            }
            return text;
        } catch (HttpStatusCodeException e) {
            log.error("OpenAI compliance API call failed with status {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString(), e);
            throw toOpenAiAppException(e);
        } catch (RestClientException e) {
            log.error("OpenAI compliance API call failed", e);
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 감사 분석 호출에 실패했습니다.");
        }
    }

    private String extractResponseText(JsonNode response) {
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

    private String normalizeJsonPayload(String payload) {
        String normalized = payload.trim();
        if (normalized.startsWith("```")) {
            normalized = normalized.replaceFirst("^```(?:json)?\\s*", "");
            normalized = normalized.replaceFirst("\\s*```$", "");
        }
        return normalized.trim();
    }

    private String sanitizeAuditPayload(String payload) throws Exception {
        JsonNode parsed = objectMapper.readTree(payload);
        if (!parsed.isObject()) {
            throw new IllegalArgumentException("감사 응답이 JSON 객체가 아닙니다.");
        }

        ObjectNode root = ((ObjectNode) parsed).deepCopy();
        int overallScore = sanitizeScore(root.path("overallScore").asInt(0));
        root.put("overallScore", overallScore);
        root.put("compliance", sanitizeCompliance(root.path("compliance").asText(""), overallScore));

        ArrayNode checklist = sanitizeChecklist(root.path("checklist"));
        ArrayNode missingTopics = sanitizeTopics(root.path("missingTopics"));
        ArrayNode recommendations = sanitizeRecommendations(root.path("recommendations"));
        JsonNode summary = sanitizeSummary(root.get("summary"));

        root.set("checklist", checklist);
        root.set("missingTopics", missingTopics);
        root.set("recommendations", recommendations);
        root.set("summary", summary);

        if (isUnusableAfterSanitize(checklist, missingTopics, recommendations, summary)) {
            throw new IllegalArgumentException("감사 응답이 정제 후 무의미합니다.");
        }

        return objectMapper.writeValueAsString(root);
    }

    private ArrayNode sanitizeChecklist(JsonNode rawChecklist) {
        ArrayNode sanitized = objectMapper.createArrayNode();
        if (!rawChecklist.isArray()) {
            return sanitized;
        }

        for (JsonNode entry : rawChecklist) {
            if (!entry.isObject()) {
                continue;
            }

            String topic = sanitizeTopic(entry.path("topic").asText(""));
            if (!StringUtils.hasText(topic)) {
                continue;
            }

            boolean found = entry.path("found").asBoolean(false);
            int score = sanitizeScore(entry.path("score").asInt(found ? 70 : 0));
            JsonNode evidence = sanitizeEvidence(entry.get("evidence"));
            if (found && evidence.isNull()) {
                found = false;
            }

            ObjectNode item = objectMapper.createObjectNode();
            item.put("topic", topic);
            item.put("found", found);
            item.set("evidence", evidence);
            item.put("score", score);
            sanitized.add(item);
        }
        return sanitized;
    }

    private ArrayNode sanitizeTopics(JsonNode rawTopics) {
        ArrayNode sanitized = objectMapper.createArrayNode();
        if (!rawTopics.isArray()) {
            return sanitized;
        }

        Set<String> dedup = new LinkedHashSet<>();
        for (JsonNode topicNode : rawTopics) {
            String topic = sanitizeTopic(topicNode.asText(""));
            if (!StringUtils.hasText(topic)) {
                continue;
            }
            if (dedup.add(topic)) {
                sanitized.add(topic);
            }
        }
        return sanitized;
    }

    private ArrayNode sanitizeRecommendations(JsonNode rawRecommendations) {
        ArrayNode sanitized = objectMapper.createArrayNode();
        if (!rawRecommendations.isArray()) {
            return sanitized;
        }

        Set<String> dedup = new LinkedHashSet<>();
        for (JsonNode recommendationNode : rawRecommendations) {
            String recommendation = sanitizeSentence(recommendationNode.asText(""));
            if (!StringUtils.hasText(recommendation)) {
                continue;
            }
            if (dedup.add(recommendation)) {
                sanitized.add(recommendation);
            }
        }
        return sanitized;
    }

    private JsonNode sanitizeSummary(JsonNode rawSummary) {
        if (rawSummary == null || rawSummary.isNull()) {
            return NullNode.getInstance();
        }
        String summary = sanitizeSentence(rawSummary.asText(""));
        if (!StringUtils.hasText(summary)) {
            return NullNode.getInstance();
        }
        return objectMapper.getNodeFactory().textNode(summary);
    }

    private JsonNode sanitizeEvidence(JsonNode rawEvidence) {
        if (rawEvidence == null || rawEvidence.isNull()) {
            return NullNode.getInstance();
        }
        String evidence = sanitizeSentence(rawEvidence.asText(""));
        if (!StringUtils.hasText(evidence)) {
            return NullNode.getInstance();
        }
        return objectMapper.getNodeFactory().textNode(evidence);
    }

    private String sanitizeTopic(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String topic = raw.trim();
        if (topic.length() < 2 || topic.length() > 120) {
            return null;
        }
        if (!isReadableText(topic) || !hasNaturalWordShape(topic)) {
            return null;
        }
        return topic;
    }

    private String sanitizeSentence(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String sentence = raw.trim();
        if (sentence.length() < 2 || sentence.length() > 1200) {
            return null;
        }
        if (!isReadableText(sentence) || !hasNaturalWordShape(sentence)) {
            return null;
        }
        return sentence;
    }

    private boolean isReadableText(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }

        String trimmed = value.trim();
        if (trimmed.contains("\uFFFD")) {
            return false;
        }

        int letterOrDigitCount = 0;
        int disallowedSymbolCount = 0;
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (Character.isISOControl(ch) && !Character.isWhitespace(ch)) {
                return false;
            }
            if (Character.isLetterOrDigit(ch)) {
                letterOrDigitCount++;
                continue;
            }
            if (Character.isWhitespace(ch) || isAllowedPunctuation(ch)) {
                continue;
            }
            disallowedSymbolCount++;
        }

        if (letterOrDigitCount < 2) {
            return false;
        }
        return disallowedSymbolCount <= letterOrDigitCount;
    }

    private boolean isAllowedPunctuation(char ch) {
        return ".,!?()[]{}:;\"'/-_+&%~·".indexOf(ch) >= 0;
    }

    private boolean hasNaturalWordShape(String value) {
        String[] tokens = value.trim().split("\\s+");
        int meaningfulTokenCount = 0;
        int singleCharTokenCount = 0;
        int tokenLengthSum = 0;

        for (String token : tokens) {
            String alnum = token.replaceAll("[^\\p{L}\\p{N}]", "");
            if (alnum.isEmpty()) {
                continue;
            }
            tokenLengthSum += alnum.length();
            if (alnum.length() >= 2) {
                meaningfulTokenCount++;
            } else {
                singleCharTokenCount++;
            }
        }

        int totalTokenCount = meaningfulTokenCount + singleCharTokenCount;
        if (meaningfulTokenCount == 0 || totalTokenCount == 0) {
            return false;
        }

        double singleCharRatio = (double) singleCharTokenCount / totalTokenCount;
        if (singleCharRatio > 0.34d) {
            return false;
        }

        double averageTokenLength = (double) tokenLengthSum / totalTokenCount;
        return averageTokenLength >= 2.0d;
    }

    private int sanitizeScore(int score) {
        if (score < 0) {
            return 0;
        }
        if (score > 100) {
            return 100;
        }
        return score;
    }

    private String sanitizeCompliance(String rawCompliance, int overallScore) {
        String compliance = StringUtils.hasText(rawCompliance) ? rawCompliance.trim().toUpperCase() : "";
        if ("PASS".equals(compliance) || "PARTIAL".equals(compliance) || "FAIL".equals(compliance)) {
            return compliance;
        }
        if (overallScore >= 80) {
            return "PASS";
        }
        if (overallScore >= 50) {
            return "PARTIAL";
        }
        return "FAIL";
    }

    private boolean isUnusableAfterSanitize(ArrayNode checklist,
                                            ArrayNode missingTopics,
                                            ArrayNode recommendations,
                                            JsonNode summary) {
        boolean summaryExists = summary != null && !summary.isNull() && StringUtils.hasText(summary.asText(""));
        return checklist.isEmpty()
                && missingTopics.isEmpty()
                && recommendations.isEmpty()
                && !summaryExists;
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
        return new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "OpenAI 감사 분석 호출에 실패했습니다.");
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
