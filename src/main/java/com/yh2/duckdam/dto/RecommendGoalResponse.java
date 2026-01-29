package com.yh2.duckdam.dto;

import com.yh2.duckdam.entity.RecommendGoal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendGoalResponse
{
    public List<RecommendGoal> data;
}
