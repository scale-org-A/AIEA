package com.eduaudit.be.config;

import com.eduaudit.be.domain.guideline.Guideline;
import com.eduaudit.be.domain.guideline.GuidelineRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final GuidelineRepository guidelineRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (guidelineRepository.count() > 0) {
            log.info("Initial guideline data already exists, skipping.");
            return;
        }
        log.info("Inserting initial guideline data...");

        Guideline privacyGuideline = Guideline.builder()
                .category("개인정보보호")
                .title("개인정보 보호법 기본 교육 가이드라인 (2024)")
                .requiredTopics("""
                        ["개인정보의 정의 및 종류","정보주체의 권리 (열람·정정·삭제·처리정지)","개인정보 수집·이용의 적법 요건","개인정보 보호책임자(CPO)의 역할","개인정보 침해사고 대응 절차"]""".strip())
                .keywords("""
                        ["개인정보","정보주체","동의","CPO","개인정보보호법","민감정보","열람권"]""".strip())
                .checkpoints("""
                        [{"description":"개인정보 정의 명확히 설명","weight":0.20},{"description":"정보주체 권리 4가지 이상 언급","weight":0.25},{"description":"적법 수집 요건 설명","weight":0.20},{"description":"CPO 역할 설명","weight":0.15},{"description":"침해사고 대응 절차 설명","weight":0.20}]""".strip())
                .minimumDurationMinutes(60)
                .isDefault(true)
                .isActive(true)
                .build();

        Guideline safetyGuideline = Guideline.builder()
                .category("안전교육")
                .title("산업안전보건법 기본 교육 가이드라인")
                .requiredTopics("""
                        ["산업재해의 정의 및 주요 유형","산업안전보건법 주요 의무사항","작업중지권 행사 요건","안전보건교육 실시 방법","중대재해처벌법 개요"]""".strip())
                .keywords("""
                        ["산업재해","안전","보건","작업중지권","중대재해","안전보건교육"]""".strip())
                .checkpoints("""
                        [{"description":"산업재해 주요 유형 3가지 이상 설명","weight":0.25},{"description":"사업주 안전보건 의무사항 설명","weight":0.25},{"description":"작업중지권 행사 요건 설명","weight":0.20},{"description":"정기 안전보건교육 내용 설명","weight":0.15},{"description":"중대재해처벌법 적용 기준 설명","weight":0.15}]""".strip())
                .minimumDurationMinutes(120)
                .isDefault(false)
                .isActive(true)
                .build();

        guidelineRepository.saveAll(List.of(privacyGuideline, safetyGuideline));
        log.info("Inserted {} initial guidelines.", guidelineRepository.count());
    }
}
