package com.yh2.duckdam.dao;

import com.yh2.duckdam.dto.GoalStepFeatureRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;

@Repository
@RequiredArgsConstructor
public class GoalStepPredictionDao {

    private final JdbcTemplate jdbcTemplate;

    public GoalStepFeatureRow findFeatures(long stepId) {
        return jdbcTemplate.queryForObject(""" 
    SELECT
      u.age AS age,
      u.gender AS gender,
      u.comment AS comment,
      g.category AS category,
      g.start_date AS start_date,
      g.end_date AS end_date,
      g.title AS goal_title,
      gs.step_content AS step_content,
      gs.difficulty AS difficulty,
      gs.reward_point AS reward_point,
      HOUR(gs.scheduled_time) AS scheduled_hour,
      gs.step_order AS step_order
    FROM goal_steps gs
    JOIN goals g ON g.id = gs.goal_id
    JOIN users u ON u.id = g.user_id
    WHERE gs.id = ?
""", (rs, rowNum) -> {

            Integer scheduledHour = rs.getObject("scheduled_hour") == null
                    ? null
                    : ((Number) rs.getObject("scheduled_hour")).intValue();

            return new GoalStepFeatureRow(
                    rs.getInt("age"),
                    rs.getString("gender"),
                    rs.getString("comment"),
                    rs.getString("category"),
                    rs.getDate("start_date").toLocalDate(),
                    rs.getDate("end_date").toLocalDate(),
                    rs.getString("goal_title"),
                    rs.getString("step_content"),
                    rs.getString("difficulty"),      // ✅ 너 DB가 EASY/NORMAL/HARD니까 String으로
                    rs.getInt("reward_point"),
                    scheduledHour,
                    rs.getInt("step_order")
            );
        }, stepId);
    }
}

