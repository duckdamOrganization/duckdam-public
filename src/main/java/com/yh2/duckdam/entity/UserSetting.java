package com.yh2.duckdam.entity;

import lombok.Data;

@Data
public class UserSetting
{
    private Long userId;
    private String alarmFrequency;
    private String alarmSound;
    private String aiMessageMode;
    private Boolean isPushOn;
    private Integer isDarkMode;
}
