package com.yh2.duckdam.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserBorder
{
    private Long userId;
    private Long borderId;
    private String acquiredAt;
    private String expiresAt;
}
