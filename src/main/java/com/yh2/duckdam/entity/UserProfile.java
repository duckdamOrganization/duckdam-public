package com.yh2.duckdam.entity;

import lombok.Data;

@Data
public class UserProfile
{
    private Long userId;
    private Integer totalRankPoint;
    private String tier;
    private Long equippedBorderId;
}
