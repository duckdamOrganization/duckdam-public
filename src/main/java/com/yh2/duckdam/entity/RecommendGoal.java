package com.yh2.duckdam.entity;

import lombok.Data;

@Data
public class RecommendGoal
{
    private Long id;
    private Integer age;
    private String gender;
    private String content;
    private Long population;
}
