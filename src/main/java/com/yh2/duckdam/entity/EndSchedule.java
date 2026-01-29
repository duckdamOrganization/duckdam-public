package com.yh2.duckdam.entity;

import lombok.Data;

@Data
public class EndSchedule
{
    private String goalTitle;
    private String stepTitle;
    private String imgUrl;
    private String comment;
    private String aiComment;
    private String tags;
    private Integer point;
    private String difficulty;  // ← NEW: "EASY", "NORMAL", "HARD", "EXTREME"
    private Integer duckType;
    private String completedAt;
}
