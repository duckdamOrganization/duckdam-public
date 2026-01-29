package com.yh2.duckdam.dao;

import com.yh2.duckdam.entity.MonthSchedule;
import com.yh2.duckdam.entity.TodaySchedule;
import com.yh2.duckdam.entity.WeeklyProgress;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.*;

@Repository
public class CalendarDAO
{
    JdbcTemplate jdbcTemplate;

    public CalendarDAO(JdbcTemplate jdbcTemplate)
    {
        this.jdbcTemplate = jdbcTemplate;
    }


    public List<TodaySchedule> loadToday(Long userId, String todayDate)
    {
        // 1. schedule
        String scheduleSql =
                "SELECT s.title, CAST(s.alarm_time AS TIME) as time, " +
                        "       s.repeat_pattern as `repeat`, NULL as point, 'schedule' as type " +
                        "FROM users u JOIN schedule s ON u.id = s.user_id " +
                        "WHERE u.id = ? AND s.schedule_date = ?";

        List<TodaySchedule> schedules = jdbcTemplate.query(scheduleSql, new TodayScheduleMapper(),
                userId, todayDate);

        // 2. goal_steps
        String goalStepSql =
                "SELECT gs.step_title as title, gs.scheduled_time as time, " +
                        "       NULL as `repeat`, gs.reward_point as point, 'goalstep' as type " +
                        "FROM users u JOIN goals g ON u.id = g.user_id " +
                        "JOIN goal_steps gs ON g.id = gs.goal_id " +
                        "WHERE u.id = ? " +
                        "  AND g.start_date <= ? " +
                        "  AND (g.end_date >= ? OR g.end_date IS NULL) " +
                        "  AND (gs.frequency = 'DAILY' " +
                        "       OR (gs.frequency <> 'DAILY' " +
                        "           AND gs.`when_text` LIKE CONCAT('%', " +
                        "               CASE WEEKDAY(?) " +
                        "                   WHEN 0 THEN '월' WHEN 1 THEN '화' WHEN 2 THEN '수' " +
                        "                   WHEN 3 THEN '목' WHEN 4 THEN '금' WHEN 5 THEN '토' " +
                        "                   WHEN 6 THEN '일' END, '%')))";

        List<TodaySchedule> goalSteps = jdbcTemplate.query(goalStepSql, new TodayScheduleMapper(),
                userId, todayDate, todayDate, todayDate);

        // 3. Java에서 합치고 시간순 정렬
        List<TodaySchedule> combined = new ArrayList<>();
        combined.addAll(schedules);
        combined.addAll(goalSteps);

        combined.sort(Comparator.comparing(TodaySchedule::getTime,
                Comparator.nullsFirst(Comparator.naturalOrder())));

        return combined;
    }

    public List<MonthSchedule> loadMonth(Long userId, String monthDate)
    {
        // monthDate = "2026-02" 형식으로 들어옴

        // 시작일: 해당 월의 1일
        String start_date = monthDate + "-01";

        // 종료일: 해당 월의 마지막 날 자동 계산
        String[] parts = monthDate.split("-");
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]);

        YearMonth yearMonth = YearMonth.of(year, month);
        int lastDay = yearMonth.lengthOfMonth();  // 28, 29, 30, 31 자동 계산

        String end_date = String.format("%s-%02d", monthDate, lastDay);

        String sql = "SELECT " +
                "    g.title AS title, " +
                "    g.start_date AS start_date, " +
                "    g.end_date AS end_date, " +
                "    COALESCE(gs.frequency, 'DAILY') AS frequency, " +
                "    gs.when_text AS when_text " +
                "FROM users u " +
                "JOIN goals g ON u.id = g.user_id " +
                "LEFT JOIN goal_steps gs ON g.id = gs.goal_id " +
                "WHERE u.id = ? " +
                "    AND g.start_date <= ? " +
                "    AND g.end_date >= ? " +
                "ORDER BY g.start_date";

        List<MonthSchedule> allSchedules = jdbcTemplate.query(sql, new MonthScheduleMapper(),
                userId, end_date, start_date);

        // ✅ Java에서 중복 제거
        Map<String, MonthSchedule> uniqueSchedules = new LinkedHashMap<>();
        for (MonthSchedule schedule : allSchedules) {
            String key = schedule.getTitle() + "|" +
                    schedule.getStartDate() + "|" +
                    schedule.getEndDate();

            if (!uniqueSchedules.containsKey(key)) {
                uniqueSchedules.put(key, schedule);
            } else {
                MonthSchedule existing = uniqueSchedules.get(key);
                if (schedule.getWhenText() != null && existing.getWhenText() != null) {
                    if (!existing.getWhenText().contains(schedule.getWhenText())) {
                        String merged = existing.getWhenText() + "," + schedule.getWhenText();
                        existing.setWhenText(merged);
                    }
                }
            }
        }

        return new ArrayList<>(uniqueSchedules.values());
    }

    public WeeklyProgress weeklyprogress(Long userId)
    {
        String sql = "SELECT\n" +
                "    COUNT(*) AS total_step_count,\n" +
                "    SUM(gs.is_completed = true) AS completed_step_count,\n" +
                "    SUM(gs.is_completed = false) AS remaining_step_count,\n" +
                "    ROUND(\n" +
                "        SUM(gs.is_completed = true) / COUNT(*) * 100\n" +
                "    ) AS progress_percent\n" +
                "FROM goals g\n" +
                "JOIN goal_steps gs ON g.id = gs.goal_id\n" +
                "WHERE g.user_id = ?\n" +
                "  AND gs.when_text BETWEEN\n" +
                "      DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY)\n" +
                "  AND DATE_ADD(\n" +
                "      DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY),\n" +
                "      INTERVAL 6 DAY\n" +
                "  );";

        return jdbcTemplate.queryForObject(sql, new ProgressPercentMapper(), userId);
    }


    private class TodayScheduleMapper implements RowMapper<TodaySchedule>
    {
        @Override
        public TodaySchedule mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            TodaySchedule todaySchedule = new TodaySchedule();
            todaySchedule.setTitle(rs.getString("title"));
            todaySchedule.setTime(rs.getString("time"));
            todaySchedule.setRepeat(rs.getString("repeat"));
            todaySchedule.setPoint(rs.getObject("point") != null ? rs.getInt("point") : null);
            todaySchedule.setType(rs.getString("type"));
            return todaySchedule;
        }
    }

    private class MonthScheduleMapper implements RowMapper<MonthSchedule>
    {
        @Override
        public MonthSchedule mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            MonthSchedule monthSchedule = new MonthSchedule();
            monthSchedule.setTitle(rs.getString("title"));
            monthSchedule.setStartDate(rs.getString("start_date"));
            monthSchedule.setEndDate(rs.getString("end_date"));

            String frequency = rs.getString("frequency");
            monthSchedule.setFrequency(frequency);

            String whenText = rs.getString("when_text");
            monthSchedule.setWhenText("DAILY".equals(frequency) ? null : whenText);

            return monthSchedule;
        }
    }

    private class ProgressPercentMapper implements RowMapper<WeeklyProgress>
    {
        @Override
        public WeeklyProgress mapRow(ResultSet rs, int rowNum) throws SQLException
        {
            WeeklyProgress weeklyProgress = new WeeklyProgress();
            weeklyProgress.setTotalStepCount(rs.getInt("total_step_count"));
            weeklyProgress.setCompletedStepCount(rs.getInt("completed_step_count"));
            weeklyProgress.setRemainingStepCount(rs.getInt("remaining_step_count"));
            weeklyProgress.setProgressPercent(rs.getDouble("progress_percent"));
            return weeklyProgress;
        }
    }
}
