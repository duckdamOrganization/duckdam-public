package com.yh2.duckdam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlandetailResponse {
    private Long goalId;
    private String tag;
    private List<StepInfo> steps;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepInfo {
        private Long id;
        private String stepTitle;
        private String stepContent;
        private String whenText;
        private String scheduledTime;
        private String difficulty;
        private int rewardPoint;
    }
}