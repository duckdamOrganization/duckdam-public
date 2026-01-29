package com.yh2.duckdam.domain;

import java.util.Locale;

public enum GoalCategory {

    운동,
    다이어트,
    공부,
    파이낸스,
    취미,
    기타;

    /**
     * LLM / 사용자 / 외부 입력으로 들어온 값을
     * 서버 내부에서 안전한 GoalCategory로 변환한다.
     */
    public static GoalCategory from(String raw) {
        if (raw == null || raw.isBlank()) {
            return 기타;
        }

        String t = raw.trim();

        // 1) 정확히 일치 (한글)
        for (GoalCategory c : values()) {
            if (c.name().equals(t)) {
                return c;
            }
        }

        // 2) 영어 방어 (LLM이 영어로 뱉었을 경우)
        String u = t.toUpperCase(Locale.ROOT);

        return switch (u) {
            case "EXERCISE", "WORKOUT", "SPORTS" -> 운동;
            case "DIET", "DIETING", "WEIGHT_LOSS" -> 다이어트;
            case "STUDY", "LEARNING", "EDUCATION" -> 공부;
            case "FINANCE", "MONEY", "ECONOMY" -> 파이낸스;
            case "HOBBY", "FUN", "LEISURE" -> 취미;
            default -> 기타;
        };
    }
}
