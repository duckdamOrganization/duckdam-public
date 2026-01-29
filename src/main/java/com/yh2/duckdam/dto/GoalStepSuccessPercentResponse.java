package com.yh2.duckdam.dto;

public record GoalStepSuccessPercentResponse(
        long stepId,
        double successProbability,
        double successPercent,
        String modelVersion
) {}
