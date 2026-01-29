package com.yh2.duckdam.dto;

import java.time.LocalDate;

public record GoalStepFeatureRow(
        int age,
        String gender,
        String comment,       // "매우 나태함" 등 원문
        String category,      // goals.category
        LocalDate startDate,
        LocalDate endDate,
        String goalTitle,
        String stepContent,
        String difficulty,
        int rewardPoint,
        Integer scheduledHour, // NULL 가능
        int stepOrder
) {}
