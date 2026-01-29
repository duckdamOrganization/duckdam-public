package com.yh2.duckdam.dto;

import lombok.Data;

@Data
public class PredictRequest {

    private int difficulty;
    private int durationDays;
    private int successCount;
    private int failCount;
    private int age;
    private int gender;

    private int categoryStudy;
    private int categoryExercise;
    private int categoryLifestyle;
    private int categoryHobby;
    private int categoryWork;
}
