package com.yh2.duckdam.dao;


import com.yh2.duckdam.entity.Todolist;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class TodoDAO {
    private final JdbcTemplate jdbcTemplate;

    public TodoDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // CREATE
    public Todolist save(Todolist todolist) {
        String sql = "INSERT INTO schedule (user_id, title, repeat_pattern, alarm_time, alarm_setting ,schedule_date) VALUES (?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setLong(1, todolist.getUserId());
            ps.setString(2, todolist.getTitle());
            ps.setString(3, todolist.getRepeatPattern());
            ps.setString(4, todolist.getAlarmTime());
            ps.setString(5, todolist.getAlarmSetting());
            ps.setString(6, todolist.getScheduleDate());
            return ps;
        }, keyHolder);
        todolist.setId(keyHolder.getKey().longValue());
        return todolist;
    }

    // READ
    public List<Todolist> findByUserId(Long userId) {
        return jdbcTemplate.query(
                "SELECT * FROM schedule WHERE user_id = ? ORDER BY schedule_date",
                new BeanPropertyRowMapper<>(Todolist.class), userId
        );
    }

    public Todolist findByUserIdAndScheduleId(Long userId, Long scheduleid) {
        return jdbcTemplate.queryForObject(
                "SELECT id, user_id, title, repeat_pattern, alarm_time, schedule_date, " +
                        "       is_completed AS isComplete " +
                        "FROM schedule " +
                        "WHERE user_id = ? AND id = ? " +
                        "ORDER BY schedule_date",
                new BeanPropertyRowMapper<>(Todolist.class), userId, scheduleid
        );
    }

    // UPDATE
    public int updateSchedule(Long id, Long userId, String title, String repeatPattern,
                              String alarmTime, String alarmSetting ,String scheduleDate)
    {
        String sql = "UPDATE schedule SET title = ?, repeat_pattern = ?, alarm_time = ?, " +
                "alarm_setting = ?, schedule_date = ? WHERE id = ? AND user_id = ?";
        return jdbcTemplate.update(sql, title, repeatPattern, alarmTime, alarmSetting ,scheduleDate, id, userId);
    }

    // 일정 완료 전환
    public int updateCompleteTrue(Long id, Long userId)
    {
        String sql = "update schedule\n" +
                "set is_completed = true\n" +
                "where user_id = ? and id = ?;";
        return jdbcTemplate.update(sql, userId, id);
    }

    // 일정 완료 해제
    public int updateCompleteFalse(Long id, Long userId)
    {
        String sql = "update schedule\n" +
                "set is_completed = false\n" +
                "where user_id = ? and id = ?;";
        return jdbcTemplate.update(sql, userId, id);
    }

    // DELETE
    public int deleteSchedule(Long id, Long userId) {
        String sql = "DELETE FROM schedule WHERE id = ? AND user_id = ?";
        return jdbcTemplate.update(sql, id, userId);
    }
}
