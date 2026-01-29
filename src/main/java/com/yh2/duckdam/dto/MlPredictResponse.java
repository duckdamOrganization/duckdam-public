package com.yh2.duckdam.dto;

public record MlPredictResponse(
        double success_probability,
        double success_percent
) {}
