package com.yh2.duckdam.dto;


import com.yh2.duckdam.entity.MonthSchedule;
import com.yh2.duckdam.entity.WeeklyProgress;

import java.util.List;

public class MonthScheduleResponse
{
    public List<MonthSchedule> monthSchedule;

    public MonthScheduleResponse(List<MonthSchedule> monthSchedule)
    {
        this.monthSchedule = monthSchedule;
    }
}
