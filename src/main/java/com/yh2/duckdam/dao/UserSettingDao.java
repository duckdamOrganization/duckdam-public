package com.yh2.duckdam.dao;

import com.yh2.duckdam.entity.UserSetting;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserSettingDao {

    private final JdbcTemplate jdbcTemplate;

    public UserSetting findByUserId(Long userId) {
        String sql = """
        SELECT user_id, alarm_frequency, alarm_sound, ai_message_mode, is_push_on, is_dark_mode
        FROM user_settings
        WHERE user_id = ?
        """;

        return jdbcTemplate.queryForObject(sql, (rs, n) -> {
            UserSetting s = new UserSetting();
            s.setUserId(rs.getLong("user_id"));
            s.setAlarmFrequency(rs.getString("alarm_frequency"));
            s.setAlarmSound(rs.getString("alarm_sound"));
            s.setAiMessageMode(rs.getString("ai_message_mode"));
            s.setIsPushOn(rs.getBoolean("is_push_on"));
            s.setIsDarkMode(rs.getInt("is_dark_mode"));
            return s;
        }, userId);
    }
}
