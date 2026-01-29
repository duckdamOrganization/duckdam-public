package com.yh2.duckdam.dto;

import com.yh2.duckdam.entity.MainGoalSteps;
import com.yh2.duckdam.entity.MainTodoList;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MainResponse {
    private boolean isSetGoal;
    private List<MainGoalSteps> goalSteps;
    private List<MainGoalSteps> timeOutSteps;
    private List<MainTodoList> todoList;
}

