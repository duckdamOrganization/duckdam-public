package com.yh2.duckdam.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeeklyProgress
{
    private Integer totalStepCount;
    private Integer completedStepCount;
    private Integer remainingStepCount;
    private Double progressPercent;
}
