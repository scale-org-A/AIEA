package com.eduaudit.be.service.prompt;

/**
 * 가이드라인 직렬화 헬퍼 및 샘플 데이터.
 * 실제 가이드라인은 DB에서 로드되며, 이 클래스는 프롬프트용 텍스트 직렬화와 샘플 제공을 담당.
 */
public final class GuidelineSchema {

    private GuidelineSchema() {}

    /**
     * 개인정보보호 교육 가이드라인 샘플.
     * 테스트/개발 환경에서 DB 없이도 프롬프트를 검증할 수 있도록 제공.
     */
    public static final String SAMPLE_PRIVACY_EDUCATION = """
            카테고리: 개인정보보호 교육
            제목: 개인정보 보호법 기본 교육 가이드라인 (2024)

            필수 주제 (모두 다뤄야 합니다):
            1. 개인정보의 정의 및 종류 (일반/민감/고유식별정보)
            2. 정보주체의 권리 (열람·정정·삭제·처리정지 요구권)
            3. 개인정보 수집·이용의 적법 요건 (동의 원칙, 최소 수집)
            4. 개인정보 보호책임자(CPO)의 역할과 의무
            5. 개인정보 침해사고 대응 절차 및 신고 의무

            체크포인트 (각 항목 가중치):
            - 개인정보 정의 명확히 설명 (weight: 0.20)
            - 정보주체 권리 4가지 이상 언급 (weight: 0.25)
            - 적법 수집 요건 설명 (weight: 0.20)
            - CPO 역할 설명 (weight: 0.15)
            - 침해사고 대응 절차 설명 (weight: 0.20)

            최소 교육 시간: 60분
            키워드: 개인정보, 정보주체, 동의, CPO, 개인정보보호법, 민감정보, 열람권
            """;

    /**
     * 가이드라인 객체의 필드들을 프롬프트용 텍스트로 직렬화.
     *
     * @param category       카테고리 (예: "개인정보보호 교육")
     * @param title          가이드라인 제목
     * @param requiredTopics 필수 주제 JSON 문자열
     * @param checkpoints    체크포인트 JSON 문자열
     * @param keywords       키워드 JSON 문자열
     * @return 프롬프트에 삽입할 텍스트
     */
    public static String serialize(String category, String title,
                                   String requiredTopics, String checkpoints, String keywords) {
        return String.format("""
                카테고리: %s
                제목: %s
                필수 주제: %s
                체크포인트: %s
                키워드: %s
                """, category, title, requiredTopics, checkpoints, keywords);
    }
}
