package com.eduaudit.be.service.alignment;

import org.springframework.stereotype.Component;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class KeywordTfidfLearningObjectiveAlignmentAnalyzer implements LearningObjectiveAlignmentAnalyzer {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "that", "with", "this", "from", "into",
            "입니다", "합니다", "그리고", "또한", "통해", "대한", "수", "있는", "있다",
            "이해", "설명", "할", "학습", "강의"
    );
    private static final int MIN_TRANSCRIPT_LENGTH = 20;
    private static final int MIN_TRANSCRIPT_TOKEN_COUNT = 8;
    private static final int MATCH_THRESHOLD = 60;

    @Override
    public String getAnalyzerType() {
        return "KEYWORD_TFIDF_V1";
    }

    @Override
    public LearningObjectiveAlignmentResult analyze(List<String> learningObjectives, String transcript) {
        List<String> objectives = normalizeObjectives(learningObjectives);
        String normalizedTranscript = normalizeText(transcript);

        if (objectives.isEmpty()) {
            return buildEmptyResult(
                    LearningObjectiveAlignmentResult.AnalysisState.NO_OBJECTIVES,
                    "학습목표가 등록되지 않아 비교할 수 없습니다."
            );
        }

        if (normalizedTranscript.isBlank()) {
            return buildEmptyResult(
                    LearningObjectiveAlignmentResult.AnalysisState.NO_STT,
                    "STT 텍스트가 없어 학습목표 일치도를 계산할 수 없습니다."
            );
        }

        List<String> transcriptTokens = tokenize(normalizedTranscript);
        if (normalizedTranscript.length() < MIN_TRANSCRIPT_LENGTH || transcriptTokens.size() < MIN_TRANSCRIPT_TOKEN_COUNT) {
            return buildEmptyResult(
                    LearningObjectiveAlignmentResult.AnalysisState.TEXT_TOO_SHORT,
                    "STT 텍스트가 너무 짧아 신뢰할 수 있는 분석을 수행하기 어렵습니다."
            );
        }

        List<String> transcriptSentences = splitSentences(transcript);
        List<LearningObjectiveAlignmentResult.ObjectiveScore> objectiveScores = new ArrayList<>();
        for (String objective : objectives) {
            objectiveScores.add(scoreObjective(objective, normalizedTranscript, transcriptTokens, transcriptSentences));
        }

        int overallAlignment = (int) Math.round(objectiveScores.stream()
                .mapToInt(LearningObjectiveAlignmentResult.ObjectiveScore::score)
                .average()
                .orElse(0));
        int overallGapRate = 100 - overallAlignment;
        List<String> missingObjectives = objectiveScores.stream()
                .filter(item -> item.score() < MATCH_THRESHOLD)
                .map(LearningObjectiveAlignmentResult.ObjectiveScore::objective)
                .toList();
        List<String> recommendations = buildRecommendations(objectiveScores);
        String compliance = resolveCompliance(overallAlignment);
        String summary = buildSummary(objectiveScores, overallAlignment, missingObjectives);

        return new LearningObjectiveAlignmentResult(
                LearningObjectiveAlignmentResult.AnalysisState.READY,
                "학습목표와 STT를 키워드 매칭과 TF-IDF 유사도로 비교했습니다.",
                getAnalyzerType(),
                overallAlignment,
                overallGapRate,
                compliance,
                List.copyOf(objectiveScores),
                List.copyOf(missingObjectives),
                recommendations,
                summary
        );
    }

    private LearningObjectiveAlignmentResult.ObjectiveScore scoreObjective(
            String objective,
            String normalizedTranscript,
            List<String> transcriptTokens,
            List<String> transcriptSentences
    ) {
        List<String> objectiveTokens = tokenize(objective);
        List<String> keywords = extractKeywords(objectiveTokens);
        List<String> matchedKeywords = keywords.stream()
                .filter(keyword -> containsToken(transcriptTokens, keyword) || normalizedTranscript.contains(keyword))
                .toList();

        int keywordScore = keywords.isEmpty()
                ? 0
                : clampScore((int) Math.round((matchedKeywords.size() * 100.0) / keywords.size()));
        int similarityScore = calculateTfidfSimilarity(objectiveTokens, transcriptTokens);
        int combinedScore = clampScore((int) Math.round(keywordScore * 0.65 + similarityScore * 0.35));

        if (!matchedKeywords.isEmpty() && similarityScore >= 70) {
            combinedScore = Math.max(combinedScore, 80);
        }
        if (normalizedTranscript.contains(normalizeText(objective))) {
            combinedScore = 100;
        }

        boolean matched = combinedScore >= MATCH_THRESHOLD;
        String evidence = findEvidence(transcriptSentences, matchedKeywords, objective);

        return new LearningObjectiveAlignmentResult.ObjectiveScore(
                objective,
                matched,
                combinedScore,
                keywordScore,
                similarityScore,
                evidence,
                List.copyOf(matchedKeywords)
        );
    }

    private List<String> normalizeObjectives(List<String> learningObjectives) {
        if (learningObjectives == null) {
            return List.of();
        }
        return learningObjectives.stream()
                .map(this::normalizeText)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList();
    }

    private LearningObjectiveAlignmentResult buildEmptyResult(
            LearningObjectiveAlignmentResult.AnalysisState analysisState,
            String message
    ) {
        return new LearningObjectiveAlignmentResult(
                analysisState,
                message,
                getAnalyzerType(),
                null,
                null,
                null,
                List.of(),
                List.of(),
                List.of("학습목표와 STT 데이터가 준비된 뒤 다시 분석을 실행해 주세요."),
                message
        );
    }

    private String resolveCompliance(int overallAlignment) {
        if (overallAlignment >= 80) {
            return "PASS";
        }
        if (overallAlignment >= 50) {
            return "PARTIAL";
        }
        return "FAIL";
    }

    private List<String> buildRecommendations(List<LearningObjectiveAlignmentResult.ObjectiveScore> objectiveScores) {
        List<String> recommendations = objectiveScores.stream()
                .filter(item -> item.score() < MATCH_THRESHOLD)
                .map(item -> "'" + item.objective() + "' 내용을 보강하는 설명이나 예시를 추가해 주세요.")
                .limit(3)
                .toList();

        if (recommendations.isEmpty()) {
            return List.of("현재 STT 기준으로 학습목표가 전반적으로 잘 다뤄졌습니다.");
        }
        return recommendations;
    }

    private String buildSummary(
            List<LearningObjectiveAlignmentResult.ObjectiveScore> objectiveScores,
            int overallAlignment,
            List<String> missingObjectives
    ) {
        long matchedCount = objectiveScores.stream().filter(LearningObjectiveAlignmentResult.ObjectiveScore::matched).count();
        if (missingObjectives.isEmpty()) {
            return "전체 학습목표 " + objectiveScores.size() + "개 중 " + matchedCount
                    + "개가 충분히 다뤄졌고, 전체 일치도는 " + overallAlignment + "%입니다.";
        }
        return "전체 학습목표 " + objectiveScores.size() + "개 중 " + matchedCount
                + "개가 기준 점수를 넘었고, 보강이 필요한 목표는 "
                + String.join(", ", missingObjectives) + " 입니다.";
    }

    private int calculateTfidfSimilarity(List<String> objectiveTokens, List<String> transcriptTokens) {
        if (objectiveTokens.isEmpty() || transcriptTokens.isEmpty()) {
            return 0;
        }

        List<String> filteredObjectiveTokens = objectiveTokens.stream().filter(token -> !STOP_WORDS.contains(token)).toList();
        List<String> filteredTranscriptTokens = transcriptTokens.stream().filter(token -> !STOP_WORDS.contains(token)).toList();
        if (filteredObjectiveTokens.isEmpty() || filteredTranscriptTokens.isEmpty()) {
            return 0;
        }

        Map<String, Double> objectiveVector = buildTfidfVector(filteredObjectiveTokens, List.of(filteredObjectiveTokens, filteredTranscriptTokens));
        Map<String, Double> transcriptVector = buildTfidfVector(filteredTranscriptTokens, List.of(filteredObjectiveTokens, filteredTranscriptTokens));
        double cosine = cosineSimilarity(objectiveVector, transcriptVector);
        return clampScore((int) Math.round(cosine * 100));
    }

    private Map<String, Double> buildTfidfVector(List<String> documentTokens, List<List<String>> corpus) {
        Map<String, Long> tf = documentTokens.stream()
                .collect(LinkedHashMap::new, (map, token) -> map.merge(token, 1L, Long::sum), Map::putAll);

        Map<String, Double> vector = new LinkedHashMap<>();
        int documentCount = corpus.size();
        for (Map.Entry<String, Long> entry : tf.entrySet()) {
            long documentsWithToken = corpus.stream().filter(tokens -> tokens.contains(entry.getKey())).count();
            double termFrequency = entry.getValue() / (double) documentTokens.size();
            double inverseDocumentFrequency = Math.log((documentCount + 1.0) / (documentsWithToken + 1.0)) + 1.0;
            vector.put(entry.getKey(), termFrequency * inverseDocumentFrequency);
        }
        return vector;
    }

    private double cosineSimilarity(Map<String, Double> leftVector, Map<String, Double> rightVector) {
        Set<String> allKeys = new LinkedHashSet<>();
        allKeys.addAll(leftVector.keySet());
        allKeys.addAll(rightVector.keySet());

        double dot = 0.0;
        double leftNorm = 0.0;
        double rightNorm = 0.0;
        for (String key : allKeys) {
            double left = leftVector.getOrDefault(key, 0.0);
            double right = rightVector.getOrDefault(key, 0.0);
            dot += left * right;
            leftNorm += left * left;
            rightNorm += right * right;
        }
        if (leftNorm == 0.0 || rightNorm == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private List<String> extractKeywords(List<String> tokens) {
        return tokens.stream()
                .filter(token -> token.length() >= 2)
                .filter(token -> !STOP_WORDS.contains(token))
                .distinct()
                .limit(8)
                .toList();
    }

    private String findEvidence(List<String> transcriptSentences, List<String> matchedKeywords, String objective) {
        if (transcriptSentences.isEmpty()) {
            return null;
        }

        List<String> candidates = transcriptSentences.stream()
                .filter(sentence -> matchedKeywords.stream().anyMatch(sentence::contains) || sentence.contains(objective))
                .sorted(Comparator.comparingInt(String::length).reversed())
                .limit(2)
                .toList();

        if (candidates.isEmpty()) {
            return null;
        }
        return String.join(" / ", candidates);
    }

    private List<String> tokenize(String value) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(normalizeText(value));
        while (matcher.find()) {
            String normalizedToken = normalizeToken(matcher.group());
            if (!normalizedToken.isBlank()) {
                tokens.add(normalizedToken);
            }
        }
        return tokens;
    }

    private String normalizeToken(String token) {
        if (token == null) {
            return "";
        }
        String normalized = token.trim();
        if (normalized.length() >= 3) {
            normalized = normalized
                    .replaceAll("(은|는|이|가|을|를|의|와|과|에|에서|으로|로|하다|한다|입니다|수)$", "");
        }
        return normalized.trim();
    }

    private List<String> splitSentences(String transcript) {
        if (transcript == null || transcript.isBlank()) {
            return List.of();
        }

        BreakIterator iterator = BreakIterator.getSentenceInstance(Locale.KOREAN);
        iterator.setText(transcript);

        List<String> sentences = new ArrayList<>();
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            String sentence = transcript.substring(start, end).trim();
            if (!sentence.isBlank()) {
                sentences.add(sentence);
            }
        }

        if (!sentences.isEmpty()) {
            return sentences;
        }

        return List.of(transcript.split("\\R"));
    }

    private boolean containsToken(Collection<String> tokens, String target) {
        return tokens.stream().anyMatch(token -> token.equals(target));
    }

    private String normalizeText(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private int clampScore(int score) {
        return Math.max(0, Math.min(100, score));
    }
}
