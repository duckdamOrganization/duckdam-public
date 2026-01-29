package com.yh2.duckdam.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonthSchedule
{
    private String title;
    private String startDate;
    private String endDate;
    private String frequency;
    private String whenText;
}
