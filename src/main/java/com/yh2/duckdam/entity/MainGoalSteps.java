package com.yh2.duckdam.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MainGoalSteps
{
    private Long id;
    private Long goalId;
    private String goalTitle;
    private String stepTitle;
    private String frequency;
    private String whenText;
    private String scheduleTime;
}
