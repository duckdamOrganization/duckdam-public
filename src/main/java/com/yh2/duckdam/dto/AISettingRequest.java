package com.yh2.duckdam.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class AISettingRequest {
    @JsonProperty("alarm_frequency")
    private String alarmFrequency;

    @JsonProperty("alarm_sound")
    private String alarmSound;

    @JsonProperty("is_push_on")
    private Boolean isPushOn;

    @JsonProperty("ai_message_mode")
    private String aiMessageMode;
}
