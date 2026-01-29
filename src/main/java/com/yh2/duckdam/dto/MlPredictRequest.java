package com.yh2.duckdam.dto;

public record MlPredictRequest(
        int age,
        String gender,
        int comment_level,
        String category,
        int difficulty,
        int reward_point,
        int scheduled_hour,
        int step_order,
        int goal_duration_days,
        String goal_title,
        String step_content
) {}
