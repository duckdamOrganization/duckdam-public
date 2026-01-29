package com.yh2.duckdam.client;

public record AiMessage(
        String role,    // "system" | "user" | "assistant"
        String content
) {}