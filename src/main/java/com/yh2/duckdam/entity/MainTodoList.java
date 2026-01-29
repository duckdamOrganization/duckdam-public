package com.yh2.duckdam.entity;

import lombok.Data;

@Data
public class MainTodoList
{
    private Long id;
    private String title;
    private String scheduleDate;
    private String alarmTime;
    private Integer isCompleted;
}
