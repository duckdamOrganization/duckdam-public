package com.yh2.duckdam.dao;

import com.yh2.duckdam.domain.AiType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class ConversationDao {

    private final JdbcTemplate jdbcTemplate;

    public ConversationDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Long> findActiveConversationId(Long userId, String aiType) {
        String sql = """
                SELECT id
                FROM conversation
                WHERE user_id = ? AND ai_type = ? AND ai_status = 'ACTIVE'
                ORDER BY updated_at DESC
                LIMIT 1
                """;
        return jdbcTemplate.query(sql, rs -> {
            if (rs.next()) return Optional.of(rs.getLong("id"));
            return Optional.empty();
        }, userId, aiType);
    }

    public Long createConversation(Long userId, String aiType) {

        // ✅ 파라미터를 수정하지 말고, 새 변수로 안전하게 처리
        String initialType = (aiType == null || aiType.isBlank()) ? "CHAT" : aiType.trim().toUpperCase();

        String sql = """
            INSERT INTO conversation (user_id, ai_type, ai_status, created_at, updated_at)
            VALUES (?, ?, 'ACTIVE', ?, ?)
            """;

        LocalDateTime now = LocalDateTime.now();
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            ps.setLong(1, userId);
            ps.setString(2, initialType); // ✅ 여기로 변경
            ps.setObject(3, now);
            ps.setObject(4, now);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("conversation 생성 실패");
        }
        return key.longValue();
    }

    public void updateActiveGoalId(Long conversationId, Long goalId) {
        String sql = "UPDATE conversation SET active_goal_id = ?, updated_at = NOW() WHERE id = ?";
        jdbcTemplate.update(sql, goalId, conversationId);
    }


    public void touchUpdatedAt(Long conversationId) {
        String sql = "UPDATE conversation SET updated_at = ? WHERE id = ?";
        jdbcTemplate.update(sql, LocalDateTime.now(), conversationId);

    }

    public String getAiType(Long conversationId) {
        String sql = "SELECT ai_type FROM conversation WHERE id = ?";
        return jdbcTemplate.query(sql, rs -> {
            if (rs.next()) return rs.getString("ai_type");
            return null;
        }, conversationId);
    }

    public void updateAiType(Long conversationId, String aiType) {
        String sql = "UPDATE conversation SET ai_type = ?, updated_at = ? WHERE id = ?";
        jdbcTemplate.update(sql, aiType, java.time.LocalDateTime.now(), conversationId);
    }


    public void updateStatus(Long conversationId, String aiStatus) {
        String sql = "UPDATE conversation SET ai_status = ?, updated_at = ? WHERE id = ?";
        jdbcTemplate.update(sql, aiStatus, java.time.LocalDateTime.now(), conversationId);
    }

    // ✅ 핵심: CONFIRMATION일 때만 QUESTION으로 전환 (중복/연타 방지)
    public int moveToQuestionIfConfirmation(Long conversationId, Long userId) {
        String sql = """
            UPDATE conversation
            SET ai_type = ?, updated_at = ?
            WHERE id = ?
              AND user_id = ?
              AND ai_type = ?
              AND ai_status = 'ACTIVE'
            """;

        return jdbcTemplate.update(
                sql,
                AiType.QUESTION.name(),
                LocalDateTime.now(),
                conversationId,
                userId,
                AiType.CONFIRMATION.name()
        );
    }

    public record ActiveConversation(Long id, String aiType) {}

    public ActiveConversation findLatestActiveConversation(Long userId) {
        String sql = """
            SELECT id, ai_type
            FROM conversation
            WHERE user_id = ? AND ai_status = 'ACTIVE'
            ORDER BY updated_at DESC
            LIMIT 1
            """;

        return jdbcTemplate.query(sql, rs -> {
            if (rs.next()) {
                return new ActiveConversation(rs.getLong("id"), rs.getString("ai_type"));
            }
            return null;
        }, userId);
    }

    public boolean isOwner(Long conversationId, Long userId) {
        String sql = "SELECT COUNT(*) FROM conversation WHERE id=? AND user_id=?";
        Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, conversationId, userId);
        return cnt != null && cnt > 0;
    }

}