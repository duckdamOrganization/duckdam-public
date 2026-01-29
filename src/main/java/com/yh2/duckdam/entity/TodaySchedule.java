package com.yh2.duckdam.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TodaySchedule
{
    private String title;
    private String time;
    private String repeat;
    private Integer point;
    private String type;
}
