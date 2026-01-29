package com.yh2.duckdam.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class UserSettingProfile
{
    private String nickname;
    private String tier;
    private Integer totalRankPoint;
    private String profileImgUrl;

    @JsonProperty("created_at")
    private String createdAt;
    private Long equippedBorderId;
    private String type;
    private List<String> typeList;
    private String comment;
}
