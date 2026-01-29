package com.yh2.duckdam.entity;

import lombok.Data;

@Data
public class AISetting
{
    private String alarmFrequency;
    private String alarmSound;
    private Boolean isPushOn;
    private String aiMessageMode;
}
