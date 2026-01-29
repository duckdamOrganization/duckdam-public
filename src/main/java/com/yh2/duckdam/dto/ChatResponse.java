// =======================================================
// 3) ChatResponse 전체 (difficulty 포함 버전)
// 파일: com.yh2.duckdam.dto.ChatResponse
// =======================================================
package com.yh2.duckdam.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ChatResponse(
        Long conversationId,
        List<MessageDto> messages,
        PlanDto plan
) {
    public record MessageDto(
            String role,
            String aiType,
            String text,
            LocalDateTime createdAt
    ) {}

    public record PlanDto(
            String goalTitle,
            String goalCategory,
            Integer horizonDays,
            List<PlanStepDto> steps
    ) {}

    public record PlanStepDto(
            Integer order,
            String stepTitle,
            String stepContent,
            String frequency,
            String whenText,
            String scheduledTime,
            String difficulty,
            String metric,
            Integer rewardPoint,
            Integer gracePeriodMinutes
    ) {}
}
