// =============================================
// 4) GoalStepsDao 수정 (INSERT에 scheduled_time 포함)
// 파일: com.yh2.duckdam.dao.GoalStepsDao
// =============================================
package com.yh2.duckdam.dao;

import com.yh2.duckdam.entity.GoalSteps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class GoalStepsDao {

    private final JdbcTemplate jdbcTemplate;

    public GoalStepsDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insertSteps(Long goalId, List<GoalSteps> steps) {
        String sql = """
        INSERT INTO goal_steps
        (goal_id, step_order, step_title, step_content, frequency, when_text, scheduled_time, difficulty,
         metric, reward_point, grace_period_minutes, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        LocalDateTime now = LocalDateTime.now();

        jdbcTemplate.batchUpdate(sql, steps, steps.size(), (ps, s) -> {
            ps.setLong(1, goalId);
            ps.setInt(2, s.getStepOrder());
            ps.setString(3, s.getStepTitle());
            ps.setString(4, s.getStepContent());
            ps.setString(5, s.getFrequency());
            ps.setString(6, s.getWhenText());

            // "HH:mm" -> TIME("HH:mm:00"), 없으면 NULL
            Time time = null;
            String st = s.getScheduledTime();
            if (st != null && !st.isBlank()) {
                time = Time.valueOf(st.trim() + ":00");
            }
            ps.setTime(7, time);

            ps.setString(8, s.getDifficulty()); // ✅ 추가
            ps.setString(9, s.getMetric());
            ps.setInt(10, s.getRewardPoint());
            ps.setInt(11, s.getGracePeriodMinutes());
            ps.setObject(12, now);
            ps.setObject(13, now);
        });
    }

    public GoalSteps getGoalStepsById(Long stepId)
    {
        String sql = "select * from goal_steps where id = ?;";
        return jdbcTemplate.queryForObject(sql, new GoalStepsRowMapper(), stepId);
    }

    // 인증 성공 시 goal_steps의 완료 관련 컬럼을 업데이트 (DAO는 단순한 UPDATE만 수행)
    public void markCompleted(Long stepId, LocalDateTime completedAt, LocalDateTime completedExpiredAt) {
        String sql = "UPDATE goal_steps SET is_completed = 1, completed_at = ?, completed_expired_at = ?, updated_at = ? WHERE id = ?";
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(sql, completedAt, completedExpiredAt, now, stepId);
    }

    // 스케줄러가 호출하여 만료된 완료 상태를 초기화 (is_completed=true 이면서 completed_expired_at <= NOW())
    public void resetExpiredCompletions() {
        String sql = "UPDATE goal_steps SET is_completed = 0, completed_at = NULL, completed_expired_at = NULL, updated_at = NOW() WHERE is_completed = 1 AND completed_expired_at <= NOW()";
        jdbcTemplate.update(sql);
    }

    public void copySteps(Long id, Long newGoalId) {
        String sql = """
        INSERT INTO goal_steps
        (goal_id, step_order, step_title, step_content,
         frequency, when_text, scheduled_time,
         difficulty, metric, reward_point, grace_period_minutes,
         is_completed)
        SELECT
         ?, step_order, step_title, step_content,
         frequency, when_text, scheduled_time,
         difficulty, metric, reward_point, grace_period_minutes,
         0
        FROM goal_steps
        WHERE goal_id = ?
        ORDER BY step_order
    """;

        jdbcTemplate.update(sql, newGoalId, id);
    }

    public List<TodayStepRow> findTodaySteps() {
        String sql = """
        SELECT
            g.user_id,
            g.id AS goal_id,
            gs.id AS goal_step_id,
            g.title AS goal_title,
            gs.step_title,
            gs.step_content,
            gs.metric,
            gs.scheduled_time,
            gs.grace_period_minutes
        FROM goal_steps gs
        JOIN goals g ON g.id = gs.goal_id
        WHERE g.status = 'ACTIVE'
          AND gs.is_completed = 0
          AND gs.scheduled_time IS NOT NULL
    """;

        return jdbcTemplate.query(sql, (rs, n) -> new TodayStepRow(
                rs.getLong("user_id"),
                rs.getLong("goal_id"),
                rs.getLong("goal_step_id"),
                rs.getString("goal_title"),
                rs.getString("step_title"),
                rs.getString("step_content"),
                rs.getString("metric"),
                rs.getTime("scheduled_time").toLocalTime(),
                rs.getInt("grace_period_minutes")
        ));
    }

    public record TodayStepRow(
            long userId,
            long goalId,
            long goalStepId,
            String goalTitle,
            String stepTitle,
            String stepContent,
            String metric,
            java.time.LocalTime scheduledTime,
            int gracePeriodMinutes
    ) {}


    private static class GoalStepsRowMapper implements RowMapper<GoalSteps>
    {
        @Override
        public GoalSteps mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            GoalSteps goalSteps = new GoalSteps();
            goalSteps.setGoalId(rs.getLong("goal_id"));
            goalSteps.setStepTitle(rs.getString("step_title"));
            goalSteps.setStepOrder(rs.getInt("step_order"));
            goalSteps.setStepContent(rs.getString("step_content"));
            goalSteps.setFrequency(rs.getString("frequency"));
            goalSteps.setWhenText(rs.getString("when_text"));
            goalSteps.setScheduledTime(rs.getTime("scheduled_time") != null ?
                    rs.getTime("scheduled_time").toString().substring(0,5) : null);
            goalSteps.setDifficulty(rs.getString("difficulty"));
            goalSteps.setMetric(rs.getString("metric"));
            goalSteps.setRewardPoint(rs.getInt("reward_point"));
            goalSteps.setGracePeriodMinutes(rs.getInt("grace_period_minutes"));
            return goalSteps;
        }
    }

    public List<NotificationTargetRow> findNotificationTargets(LocalDate today) {
        String sql = """
        SELECT
            g.user_id,
            g.id AS goal_id,
            g.title AS goal_title,
    
            gs.id AS goal_step_id,
            gs.step_title,
            gs.step_content,
            gs.when_text,
            gs.frequency,
            gs.scheduled_time,
            gs.grace_period_minutes
        FROM goal_steps gs
        JOIN goals g ON g.id = gs.goal_id
        WHERE g.status = 'ACTIVE'
          AND ? >= g.start_date
          AND (g.end_date IS NULL OR ? <= g.end_date)
          AND gs.is_completed = 0
          AND gs.scheduled_time IS NOT NULL
        """;

        return jdbcTemplate.query(sql, (rs, n) -> new NotificationTargetRow(
                rs.getLong("user_id"),
                rs.getLong("goal_id"),
                rs.getLong("goal_step_id"),
                rs.getString("goal_title"),
                rs.getString("step_title"),
                rs.getString("step_content"),
                rs.getString("when_text"),
                rs.getString("frequency"),
                rs.getTime("scheduled_time").toLocalTime(),
                rs.getInt("grace_period_minutes")
        ), today, today);
    }

    public record NotificationTargetRow(
            long userId,
            long goalId,
            long goalStepId,
            String goalTitle,
            String stepTitle,
            String stepContent,
            String whenText,
            String frequency,
            LocalTime scheduledTime,
            int gracePeriodMinutes
    ) {}
}
