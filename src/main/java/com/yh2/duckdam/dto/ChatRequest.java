package com.yh2.duckdam.dto;

public class ChatRequest {
    // userId는 컨트롤러에서 JWT로 세팅할 거라서 있어도 되고 없어도 됨
    private Long userId;

    // ✅ 새로: mode (대화를 새로 시작할 때만 필요)
    // 예: "PLAN_CREATION" or "CHAT"
    private String mode;

    private String text;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}
