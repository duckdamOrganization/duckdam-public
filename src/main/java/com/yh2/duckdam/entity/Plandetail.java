package com.yh2.duckdam.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Plandetail {
    private Long id;
    private Long goalId;
    private String tag;
    // private Long userId;  // 삭제 - goal_steps에 없음
    private String stepTitle;
    private String stepContent;
    private String whenText;
    private String scheduledTime;
    private String difficulty;
    private int rewardPoint;
}