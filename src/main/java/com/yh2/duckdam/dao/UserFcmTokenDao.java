package com.yh2.duckdam.dao;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserFcmTokenDao {

    private final JdbcTemplate jdbcTemplate;

    public void upsert(Long userId, String token) {
        String sql = """
            INSERT INTO user_fcm_token (user_id, token)
            VALUES (?, ?)
            ON DUPLICATE KEY UPDATE token = VALUES(token), updated_at = CURRENT_TIMESTAMP
        """;
        jdbcTemplate.update(sql, userId, token);
    }

    public String findTokenByUserId(Long userId) {
        String sql = "SELECT token FROM user_fcm_token WHERE user_id = ?";
        return jdbcTemplate.query(sql, rs -> rs.next() ? rs.getString("token") : null, userId);
    }


    public void deleteByUserId(long userId) {
        String sql = "DELETE FROM user_fcm_token WHERE user_id = ?";
        jdbcTemplate.update(sql, userId);
    }

}
