package com.eduaudit.be.api.guideline;

import com.eduaudit.be.api.guideline.dto.*;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.guideline.Guideline;
import com.eduaudit.be.domain.guideline.GuidelineRepository;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GuidelineService {

    private final GuidelineRepository guidelineRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public List<GuidelineListResponse.GuidelineSummary> getGuidelines(int page, int size) {
        Page<Guideline> guidelinePage = guidelineRepository.findByIsActiveTrue(PageRequest.of(page, size));
        return guidelinePage.getContent().stream()
                .map(g -> new GuidelineListResponse.GuidelineSummary(
                        g.getId(), g.getCategory(), g.getTitle(),
                        countCheckpoints(g.getCheckpoints()), g.getIsDefault()))
                .toList();
    }

    public GuidelineResponse getGuideline(Long id) {
        Guideline g = guidelineRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.GUIDELINE_NOT_FOUND));
        return toResponse(g);
    }

    @Transactional
    public GuidelineResponse createGuideline(GuidelineRequest req, Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        try {
            Guideline guideline = Guideline.builder()
                    .category(req.category())
                    .title(req.title())
                    .requiredTopics(objectMapper.writeValueAsString(req.requiredTopics()))
                    .keywords(req.keywords() != null ? objectMapper.writeValueAsString(req.keywords()) : "[]")
                    .checkpoints(objectMapper.writeValueAsString(req.checkpoints()))
                    .minimumDurationMinutes(req.minimumDurationMinutes())
                    .isDefault(req.isDefault() != null ? req.isDefault() : false)
                    .createdBy(admin)
                    .build();
            return toResponse(guidelineRepository.save(guideline));
        } catch (JacksonException e) {
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }

    private GuidelineResponse toResponse(Guideline g) {
        return new GuidelineResponse(
                g.getId(), g.getCategory(), g.getTitle(),
                parseList(g.getRequiredTopics(), new TypeReference<>() {}),
                parseList(g.getKeywords(), new TypeReference<>() {}),
                parseList(g.getCheckpoints(), new TypeReference<>() {}),
                g.getMinimumDurationMinutes(), g.getIsDefault()
        );
    }

    private <T> List<T> parseList(String json, TypeReference<List<T>> type) {
        if (json == null) return List.of();
        try {
            return objectMapper.readValue(json, type);
        } catch (JacksonException e) {
            return List.of();
        }
    }

    private int countCheckpoints(String json) {
        if (json == null) return 0;
        try {
            return objectMapper.readTree(json).size();
        } catch (Exception e) {
            return 0;
        }
    }
}
