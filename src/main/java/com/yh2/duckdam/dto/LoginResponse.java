package com.yh2.duckdam.dto;

public class LoginResponse
{
    public String token;
    public String message;
    public Boolean isJoinRank;
    public Boolean isPushOn;
    public Long borderId;

    public LoginResponse(String token, String message, Boolean isJoinRank, Boolean isPushOn, Long borderId)
    {
        this.token = token;
        this.message = message;
        this.isJoinRank = isJoinRank;
        this.isPushOn = isPushOn;
        this.borderId = borderId;
    }
}
