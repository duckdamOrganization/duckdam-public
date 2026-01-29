package com.yh2.duckdam.dao;

import com.yh2.duckdam.entity.Plandetail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Slf4j
@Repository
@RequiredArgsConstructor
public class PlanDao {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Plandetail> rowMapper = (rs, rowNum) -> Plandetail.builder()
            .id(rs.getLong("id"))
            .goalId(rs.getLong("goal_id"))
            .tag(rs.getString("category"))  // goals 테이블의 category를 가져옴
            .stepTitle(rs.getString("step_title"))
            .stepContent(rs.getString("step_content"))
            .whenText(rs.getString("when_text"))
            .scheduledTime(rs.getString("scheduled_time"))
            .difficulty(rs.getString("difficulty"))
            .rewardPoint(rs.getInt("reward_point"))
            .build();

    public List<Plandetail> findByGoalIdAndUserId(Long goalId, Long userId) {
        // JOIN을 통해 goals 테이블의 category를 가져옴
        String sql = """
            SELECT gs.*,
                   g.category
            FROM goal_steps gs
            INNER JOIN goals g ON gs.goal_id = g.id
            WHERE gs.goal_id = ?
              AND g.user_id = ?
              AND gs.is_completed = 0
            ORDER BY gs.step_order
            """;

        try {
            log.debug("SQL 실행: goalId={}, userId={}", goalId, userId);
            List<Plandetail> results = jdbcTemplate.query(sql, rowMapper, goalId, userId);
            log.debug("조회된 레코드 수: {}", results.size());
            return results;
        } catch (DataAccessException e) {
            log.error("DB 조회 실패 - goalId: {}, userId: {}", goalId, userId, e);
            throw new RuntimeException("데이터베이스 조회 중 오류가 발생했습니다", e);
        }
    }
}