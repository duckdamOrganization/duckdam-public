package com.yh2.duckdam.dao;

import com.yh2.duckdam.entity.MainGoalSteps;
import com.yh2.duckdam.entity.MainTodoList;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.dao.EmptyResultDataAccessException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class MainDAO {
    private final JdbcTemplate jdbcTemplate;

    public MainDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 사용자가 goals를 가지고 있는지 확인
    public boolean hasGoals(Long userId) {
        String sql = "select count(*) from goals where user_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId);
        return count != null && count > 0;
    }

    // 골별 다음 스케줄 (각 골의 가장 빠른 미완료 스텝)
    public List<MainGoalSteps> getNextGoalStepsByGoal(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        String currentTime = now.format(DateTimeFormatter.ofPattern("HH:mm:ss"));  // 초 포함!

        // 모든 미완료 스텝 → 서비스에서 필터링
        String sql = "SELECT gs.id, g.id as goal_id, g.title as goal_title, gs.step_title, " +
                "gs.frequency, gs.when_text, gs.scheduled_time " +
                "FROM goals g JOIN goal_steps gs ON g.id = gs.goal_id " +
                "WHERE g.user_id = ? AND gs.is_completed = 0 " +
                "AND gs.scheduled_time IS NOT NULL " +
                "ORDER BY gs.goal_id, TIME(gs.scheduled_time) ASC";

        List<MainGoalSteps> allSteps = jdbcTemplate.query(sql, new RowMapper<MainGoalSteps>() {
            @Override
            public MainGoalSteps mapRow(ResultSet rs, int rowNum) throws SQLException {
                return new MainGoalSteps(
                        rs.getLong("id"),
                        rs.getLong("goal_id"),
                        rs.getString("goal_title"),
                        rs.getString("step_title"),
                        rs.getString("frequency"),
                        rs.getString("when_text"),
                        rs.getString("scheduled_time")
                );
            }
        }, userId);

        // Java에서 골별 첫번째(가장 빠른)만 선택 + 현재시간 이후만
        return allSteps.stream()
                .filter(step -> {
                    String stepTime = step.getScheduleTime();
                    if (stepTime == null) return false;
                    return stepTime.compareTo(currentTime) > 0;  // 문자열 비교로 시간 체크
                })
                .collect(Collectors.groupingBy(MainGoalSteps::getGoalTitle))
                .values()
                .stream()
                .flatMap(List::stream)
                .limit(10)  // 최대 10개 골만
                .sorted((a, b) -> a.getScheduleTime().compareTo(b.getScheduleTime()))
                .collect(Collectors.toList());
    }

    // 타임아웃 스텝 (모든 미완료 + 시간지남)
    public List<MainGoalSteps> getTimeOutSteps(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        String currentTime = now.format(DateTimeFormatter.ofPattern("HH:mm"));

        String sql = "SELECT gs.id, g.id as goal_id, g.title as goal_title, gs.step_title, " +
                "gs.frequency, gs.when_text, gs.scheduled_time " +
                "FROM goals g " +
                "JOIN goal_steps gs ON g.id = gs.goal_id " +
                "WHERE g.user_id = ? AND gs.is_completed = 0 " +
                "AND gs.scheduled_time IS NOT NULL " +
                "AND TIME(gs.scheduled_time) < TIME(?) " +
                "ORDER BY TIME(gs.scheduled_time) ASC";

        return jdbcTemplate.query(sql, new RowMapper<MainGoalSteps>() {
            @Override
            public MainGoalSteps mapRow(ResultSet rs, int rowNum) throws SQLException {
                return new MainGoalSteps(
                        rs.getLong("id"),
                        rs.getLong("goal_id"),
                        rs.getString("goal_title"),
                        rs.getString("step_title"),
                        rs.getString("frequency"),
                        rs.getString("when_text"),
                        rs.getString("scheduled_time")
                );
            }
        }, userId, currentTime);
    }

    // 오늘의 스케줄을 가져온다 (schedule_date가 YYYY-MM-DD 형식으로 저장되어 있다고 가정)
    public List<MainTodoList> getTodaySchedules(Long userId, String todayDate) {
        String sql = "select id, title, schedule_date, alarm_time, is_completed from schedule " +
                "where user_id = ? and schedule_date = ? " +
                "order by alarm_time;";

        return jdbcTemplate.query(sql, new RowMapper<MainTodoList>() {
            @Override
            public MainTodoList mapRow(ResultSet rs, int rowNum) throws SQLException {
                MainTodoList t = new MainTodoList();
                t.setId(rs.getLong("id"));
                t.setTitle(rs.getString("title"));
                t.setScheduleDate(rs.getString("schedule_date"));
                t.setAlarmTime(rs.getString("alarm_time"));
                t.setIsCompleted(rs.getInt("is_completed"));
                return t;
            }
        }, userId, todayDate);
    }
}
