package com.yh2.duckdam.dto;

import java.time.LocalTime;
import lombok.Getter;
import lombok.AllArgsConstructor;

@Getter
@AllArgsConstructor
public class GoalStepJoinRow {

    // user
    private final Long userId;

    // goal
    private final Long goalId;
    private final String goalTitle;

    // step
    private final Long goalStepId;
    private final String stepContent;
    private final String whenText;
    private final String frequency;
    private final LocalTime scheduledTime;
}
