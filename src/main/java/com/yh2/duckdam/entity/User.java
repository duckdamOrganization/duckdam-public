package com.yh2.duckdam.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class User
{
    private Long id;
    private String email;
    private String password;
    private Integer age;
    private String gender;
    private String nickname;
    private String type;
    private String comment; // 유저 성향
    private Boolean isJoinRank;

    // 소셜 로그인 관련 필드 추가
    private String provider;
    private String providerId;

    @JsonProperty("created_at")
    public String createdAt;
}
