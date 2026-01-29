package com.yh2.duckdam.dto;

import com.yh2.duckdam.entity.TodaySchedule;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TodayScheduleResponse
{
    private String date;
    private List<TodaySchedule> content;
}
