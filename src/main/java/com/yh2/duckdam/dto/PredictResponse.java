package com.yh2.duckdam.dto;

import lombok.Data;

@Data
public class PredictResponse {

    private double failProb;
    private String failLevel;
}


