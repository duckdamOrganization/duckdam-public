package com.yh2.duckdam.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TodoRequest {

    private String title;

    @JsonProperty("repeat_pattern")
    private String repeatPattern;

    @JsonProperty("alarm_time")
    private String alarmTime;        // "08:00" 같은 문자열로 받기

    @JsonProperty("alarm_setting")
    private String alarmSetting;     // "SOUND", "VIBRATE" , "REPEAT" 로 받기

    @JsonProperty("schedule_date")
    private String scheduleDate;     // "2025-12-24" 같은 문자열로 받기
}
