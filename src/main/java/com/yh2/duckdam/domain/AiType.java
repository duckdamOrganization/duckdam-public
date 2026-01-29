package com.yh2.duckdam.domain;

import java.util.Locale;

public enum AiType {
    PLAN_CREATION,
    QUESTION,
    CHAT,
    CONFIRMATION;

    public static AiType from(String raw) {
        if (raw == null) return null;
        try {
            return AiType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return null;
        }
    }
}
