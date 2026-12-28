package com.eduaudit.be.service.audit;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Slf4j
@Service
public class SttService {

    private final RestTemplate openAiRestTemplate;
    private final Executor auditTaskExecutor;
    private final FileService fileService;

    @Autowired
    public SttService(
            @Qualifier("openAiRestTemplate") RestTemplate openAiRestTemplate,
            @Qualifier("auditTaskExecutor") Executor auditTaskExecutor,
            FileService fileService) {
        this.openAiRestTemplate = openAiRestTemplate;
        this.auditTaskExecutor = auditTaskExecutor;
        this.fileService = fileService;
    }

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String openAiBaseUrl;

    @Value("${openai.stt.model:gpt-4o-mini-transcribe}")
    private String sttModel;

    @Value("${openai.stt.language:ko}")
    private String sttLanguage;

    @Value("${openai.api-key:}")
    private String openAiApiKey;

    private static final int MAX_PARALLEL_STT = 3;
    private static final int MAX_STT_ATTEMPTS = 3;
    private static final long RETRY_BACKOFF_BASE_MS = 500L;

    public record TranscribeResult(String transcript, int attempts, int maxAttempts) {}

    /**
     * 파일 크기에 따라 직접 STT 또는 청크 분할 후 병렬 STT 수행.
     */
    public String transcribe(Path filePath, String jobId) {
        return transcribeWithAttemptInfo(filePath, jobId).transcript();
    }

    public TranscribeResult transcribeWithAttemptInfo(Path filePath, String jobId) {
        AppException lastException = null;

        for (int attempt = 1; attempt <= MAX_STT_ATTEMPTS; attempt++) {
            try {
                String transcript = transcribeOnce(filePath, jobId);
                if (attempt > 1) {
                    log.info("STT succeeded after retry: attempt {}/{} (jobId={})", attempt, MAX_STT_ATTEMPTS, jobId);
                }
                return new TranscribeResult(transcript, attempt, MAX_STT_ATTEMPTS);
            } catch (AppException e) {
                lastException = e;
                log.warn(
                        "STT attempt {}/{} failed (jobId={}): {}",
                        attempt,
                        MAX_STT_ATTEMPTS,
                        jobId,
                        e.getMessage()
                );
                if (attempt < MAX_STT_ATTEMPTS) {
                    sleepBeforeRetry(attempt);
                }
            }
        }

        String reason = lastException != null && lastException.getMessage() != null
                ? lastException.getMessage()
                : "원인을 확인할 수 없습니다.";
        throw new AppException(
                ErrorCode.FILE_PROCESSING_ERROR,
                "STT 호출이 3회 모두 실패했습니다. " + reason
        );
    }

    private String transcribeOnce(Path filePath, String jobId) {
        if (fileService.needsChunking(filePath)) {
            return transcribeLargeAudio(filePath, jobId);
        }
        return callOpenAiSttApi(filePath);
    }

    private String transcribeLargeAudio(Path filePath, String jobId) {
        List<Path> chunks = fileService.splitAudio(filePath, jobId);
        try {
            return transcribeChunksInParallel(chunks);
        } finally {
            fileService.cleanupFiles(chunks);
        }
    }

    private String transcribeChunksInParallel(List<Path> chunks) {
        Semaphore semaphore = new Semaphore(MAX_PARALLEL_STT);
        List<CompletableFuture<Map.Entry<Integer, String>>> futures = IntStream
                .range(0, chunks.size())
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    try {
                        semaphore.acquire();
                        String text = callOpenAiSttApi(chunks.get(i));
                        return Map.entry(i, text);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new AppException(ErrorCode.FILE_PROCESSING_ERROR);
                    } finally {
                        semaphore.release();
                    }
                }, auditTaskExecutor))
                .collect(Collectors.toList());

        return futures.stream()
                .map(CompletableFuture::join)
                .sorted(Comparator.comparingInt(Map.Entry::getKey))
                .map(Map.Entry::getValue)
                .collect(Collectors.joining(" "));
    }

    private String callOpenAiSttApi(Path filePath) {
        if (!hasOpenAiApiKey()) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "OpenAI 인증 정보가 설정되지 않았습니다.");
        }

        MultiValueMap<String, Object> requestBody = new LinkedMultiValueMap<>();
        requestBody.add("model", sttModel);
        if (StringUtils.hasText(sttLanguage)) {
            requestBody.add("language", sttLanguage.trim());
        }
        requestBody.add("file", new FileSystemResource(filePath));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

        try {
            JsonNode response = openAiRestTemplate.postForObject(
                    openAiBaseUrl + "/audio/transcriptions",
                    requestEntity,
                    JsonNode.class
            );
            if (response == null) {
                throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "STT 응답이 비어있습니다.");
            }

            String transcript = response.path("text").asText("").trim();
            if (transcript.isBlank()) {
                throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "STT 응답 텍스트가 비어있습니다.");
            }
            return transcript;
        } catch (HttpStatusCodeException e) {
            log.error("OpenAI STT API call failed with status {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString(), e);
            throw toOpenAiSttException(e);
        } catch (RestClientException e) {
            log.error("OpenAI STT call failed for {}", filePath, e);
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "STT 처리 중 오류가 발생했습니다.");
        }
    }

    private AppException toOpenAiSttException(HttpStatusCodeException e) {
        int statusCode = e.getStatusCode().value();
        if (statusCode == 401 || statusCode == 403) {
            return new AppException(ErrorCode.FILE_PROCESSING_ERROR, "OpenAI 인증에 실패했습니다.");
        }
        if (statusCode == 429) {
            return new AppException(ErrorCode.FILE_PROCESSING_ERROR, "OpenAI STT 요청 한도를 초과했습니다. 잠시 후 다시 시도해 주세요.");
        }
        if (statusCode >= 500) {
            return new AppException(ErrorCode.FILE_PROCESSING_ERROR, "OpenAI STT 서비스가 일시적으로 불안정합니다.");
        }
        return new AppException(ErrorCode.FILE_PROCESSING_ERROR, "STT 처리 중 오류가 발생했습니다.");
    }

    private void sleepBeforeRetry(int attempt) {
        long sleepMs = RETRY_BACKOFF_BASE_MS * attempt;
        try {
            Thread.sleep(sleepMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "STT 재시도 대기 중 인터럽트가 발생했습니다.");
        }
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
