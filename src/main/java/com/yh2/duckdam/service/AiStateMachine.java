package com.yh2.duckdam.service;

import com.yh2.duckdam.domain.AiType;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;

public class AiStateMachine {

    private static final EnumMap<AiType, EnumSet<AiType>> ALLOWED = new EnumMap<>(AiType.class);

    static {
        // ✅ PLAN_CREATION: 계획 만들거나(PLAN_CREATION) / 정보 부족하면(QUESTION)
        //    ※ CONFIRMATION은 "서버가 자동 추가"하므로 모델이 굳이 뱉을 필요가 없음
        ALLOWED.put(AiType.PLAN_CREATION, EnumSet.of(AiType.PLAN_CREATION, AiType.QUESTION));

        // ✅ QUESTION: 질문을 이어가거나(QUESTION) / 충분해지면 계획 생성(PLAN_CREATION)
        ALLOWED.put(AiType.QUESTION, EnumSet.of(AiType.QUESTION, AiType.PLAN_CREATION));

        // ✅ CONFIRMATION: 모델이 이 상태에서 뭔가를 생성하는게 아니라
        //    "대기 상태" (사용자는 버튼을 누른다)
        //    그래도 만약 호출되면 CHAT 정도만 허용(안전)
        ALLOWED.put(AiType.CONFIRMATION, EnumSet.of(AiType.CHAT));

        // ✅ CHAT: 일반 대화 + 필요하면 새 계획 시작 가능
        ALLOWED.put(AiType.CHAT, EnumSet.of(AiType.CHAT, AiType.PLAN_CREATION));

    }

    public static boolean canTransition(AiType from, AiType to) {
        if (from == null || to == null) return false;
        Set<AiType> allowed = ALLOWED.get(from);
        return allowed != null && allowed.contains(to);
    }

    public static Set<AiType> allowedNext(AiType from) {
        if (from == null) return EnumSet.of(AiType.CHAT);
        Set<AiType> set = ALLOWED.get(from);
        if (set == null || set.isEmpty()) return EnumSet.of(AiType.CHAT);
        return EnumSet.copyOf(set);
    }

    /**
     * 전이 불가/파싱 실패 시 안전한 기본값
     */
    public static AiType fallback(AiType current) {
        if (current == null) return AiType.CHAT;
        return switch (current) {
            case PLAN_CREATION, QUESTION -> AiType.QUESTION;
            case CONFIRMATION -> AiType.CHAT; // CONFIRMATION에서는 그냥 안전하게 CHAT
            default -> AiType.CHAT;
        };
    }
}
