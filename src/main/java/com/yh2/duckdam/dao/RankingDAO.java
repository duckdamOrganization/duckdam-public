package com.yh2.duckdam.dao;

import com.yh2.duckdam.dto.RankingResponse;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class RankingDAO {
    private final JdbcTemplate jdbcTemplate;

    public RankingDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 전체 랭킹 TOP 100 - 포인트 0 사용자 포함  */
    public List<RankingResponse> findOverallTop100() {
        String sql = """
            SELECT userid, nickname, score, computed_tier AS tier, rnk, border_image_url
            FROM (
                SELECT u.id AS userid, u.nickname,
                       COALESCE(up.total_rankpoint, 0) AS score,
                       CASE 
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 90 THEN 'DIAMOND'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 75 THEN 'PLATINUM'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 50 THEN 'GOLD'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 25 THEN 'SILVER'
                           ELSE 'BRONZE'
                       END AS computed_tier,
                       ROW_NUMBER() OVER (ORDER BY COALESCE(up.total_rankpoint, 0) DESC) AS rnk,
                       b.image_url AS border_image_url
                FROM users u
                LEFT JOIN user_profile up ON u.id = up.user_id
                LEFT JOIN border b ON up.equipped_border_id = b.id
                WHERE u.is_join_rank = true  
            ) t ORDER BY t.rnk ASC
            LIMIT 100
            """;
        return jdbcTemplate.query(sql, new RankingRowMapper());
    }


    /** 내 전체 랭킹 - 포인트 0도 포함  */
    public RankingResponse findMyRanking(Long userId) {
        String sql = """
            SELECT userid, nickname, score, computed_tier AS tier, rnk, border_image_url
            FROM (
                SELECT u.id AS userid, u.nickname, COALESCE(up.total_rankpoint, 0) AS score,
                       CASE 
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 90 THEN 'DIAMOND'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 75 THEN 'PLATINUM'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 50 THEN 'GOLD'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 25 THEN 'SILVER'
                           ELSE 'BRONZE'
                       END AS computed_tier,
                       ROW_NUMBER() OVER (ORDER BY COALESCE(up.total_rankpoint, 0) DESC) AS rnk,
                       b.image_url AS border_image_url
                FROM users u LEFT JOIN user_profile up ON u.id = up.user_id
                LEFT JOIN border b ON up.equipped_border_id = b.id
                WHERE u.is_join_rank = true  -- 
            ) t WHERE t.userid = ?
            """;
        try {
            return jdbcTemplate.queryForObject(sql, new RankingRowMapper(), userId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }



    /** 전체 주변 랭킹 - 포인트 0 포함 */
    public List<RankingResponse> findOverallAroundMyRank(long offset, int size) {
        String sql = """
            SELECT userid, nickname, score, computed_tier AS tier, rnk, border_image_url
            FROM (
                SELECT u.id AS userid, u.nickname, COALESCE(up.total_rankpoint, 0) AS score,
                       CASE 
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 90 THEN 'DIAMOND'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 75 THEN 'PLATINUM'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 50 THEN 'GOLD'
                           WHEN COALESCE(up.total_rankpoint, 0) * 100.0 / GREATEST((
                               SELECT MAX(COALESCE(up2.total_rankpoint, 0)) FROM user_profile up2 
                               JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true
                           ), 1) >= 25 THEN 'SILVER'
                           ELSE 'BRONZE'
                       END AS computed_tier,
                       ROW_NUMBER() OVER (ORDER BY COALESCE(up.total_rankpoint, 0) DESC) AS rnk,
                       b.image_url AS border_image_url
                FROM users u LEFT JOIN user_profile up ON u.id = up.user_id
                LEFT JOIN border b ON up.equipped_border_id = b.id
                WHERE u.is_join_rank = true 
            ) t
            WHERE t.rnk BETWEEN GREATEST(1, ?) AND LEAST(10000, ? + ? - 1)
            ORDER BY t.rnk ASC
            """;
        return jdbcTemplate.query(sql, new RankingRowMapper(), offset, offset, size);
    }




    public Long countRankUsers() {
        String sql = """
            SELECT COUNT(*) FROM users u 
            WHERE u.is_join_rank = true  
            """;
        return safeQueryForObject(sql, Long.class);
    }



    private <T> T safeQueryForObject(String sql, Class<T> clazz, Object... args) {
        try {
            return jdbcTemplate.queryForObject(sql, clazz, args);
        } catch (Exception e) {
            return null;
        }
    }

    private static class RankingRowMapper implements RowMapper<RankingResponse> {
        @Override
        public RankingResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
            RankingResponse r = new RankingResponse();
            r.setUserId(rs.getLong("userid"));
            r.setNickname(rs.getString("nickname"));
            r.setScore(rs.getLong("score"));
            r.setRank(rs.getLong("rnk"));
            try { r.setTier(rs.getString("tier")); } catch (SQLException ignored) {}
            try { r.setBorderImageUrl(rs.getString("border_image_url")); } catch (SQLException ignored) {}
            return r;
        }
    }

    private static class SimpleRankingRowMapper implements RowMapper<RankingResponse> {
        @Override
        public RankingResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
            RankingResponse r = new RankingResponse();
            r.setUserId(rs.getLong("userid"));
            r.setNickname(rs.getString("nickname"));
            r.setScore(rs.getLong("score"));
            r.setRank(rs.getLong("rnk"));
            return r;
        }
    }

    /** 다음 순위까지 남은 포인트 */
    public Long findNextRankDiff(Long currentRank) {
        if (currentRank == null) return 0L;
        if (currentRank <= 1) return 0L; // 1등은 윗 순위가 없으므로 0으로 처리


         try {
             int aboveOffset = currentRank.intValue() - 2; // 한 등수 위의 0-based offset
             int currOffset = currentRank.intValue() - 1;  // 현재 등수의 0-based offset

            String sqlByRank = "SELECT COALESCE(up.total_rankpoint, 0) FROM user_profile up " +
                    "JOIN users u ON up.user_id = u.id WHERE u.is_join_rank = true " +
                    "ORDER BY COALESCE(up.total_rankpoint, 0) DESC LIMIT ?, 1";

            Long abovePoint = safeQueryForObject(sqlByRank, Long.class, Math.max(0, aboveOffset));
            Long currPoint = safeQueryForObject(sqlByRank, Long.class, Math.max(0, currOffset));

            if (abovePoint == null) return 0L; // 앞사람 정보가 없으면 0으로 처리
            if (currPoint == null) currPoint = 0L;

            long diff = abovePoint - currPoint;
            return diff > 0 ? diff : 0L; // 이미 같거나 앞사람보다 많으면 0 반환
         } catch (Exception e) {
            return 0L; // 예외가 발생하면 0으로 처리
         }
     }

    /** 완료된 스케줄 수 */
    public Long countCompletedSchedules(Long userId) {
        String sql = """
        SELECT COUNT(*) FROM goal_steps gs
        JOIN goals g ON gs.goal_id = g.id
        WHERE g.user_id = ? AND gs.is_completed = true
        """;
        try {
            return jdbcTemplate.queryForObject(sql, Long.class, userId);
        } catch (Exception e) {
            return 0L;
        }
    }

    /** 평균 성공률 */
    public Double getAverageSuccessRate(Long userId) {
        String sql = """
        SELECT ROUND(COALESCE(SUM(CASE WHEN gs.is_completed THEN 1 ELSE 0 END), 0) * 100.0 / GREATEST(COUNT(*), 1), 0)
        FROM goal_steps gs JOIN goals g ON gs.goal_id = g.id WHERE g.user_id = ?
        """;
        try {
            return jdbcTemplate.queryForObject(sql, Double.class, userId);
        } catch (Exception e) {
            return 0.0;
        }
    }


    /** 초기 랭킹 포인트 설정 */
    /*
    public void assignInitialRankPoints(Long userId) {
        String sql = """
        INSERT INTO user_profile (user_id, total_rankpoint)
        VALUES (?, COALESCE((
            SELECT SUM(gs.reward_point)
            FROM goal_steps gs JOIN goals g ON gs.goal_id = g.id
            WHERE g.user_id = ?
        ), 0))
        ON DUPLICATE KEY UPDATE total_rankpoint = VALUES(total_rankpoint)
        """;
        jdbcTemplate.update(sql, userId, userId);
    }*/

    public void resetAllTotalRankPoints() {
        String sql = "UPDATE user_profile up JOIN users u ON up.user_id = u.id SET up.total_rankpoint = 0 WHERE u.is_join_rank = true";
        jdbcTemplate.update(sql);  // 모든 랭킹 참여자 totalrankpoint = 0
    }
    // RankingDAO.java 맨 아래
    public void updateAllTiers() {
        String sql = """
        UPDATE user_profile up 
        JOIN users u ON up.user_id = u.id 
        SET up.tier = CASE 
            WHEN COALESCE(up.total_rankpoint, 0) >= (SELECT GREATEST(MAX(COALESCE(up2.total_rankpoint, 0)), 1) * 0.90 FROM user_profile up2 JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true) THEN 'DIAMOND'
            WHEN COALESCE(up.total_rankpoint, 0) >= (SELECT GREATEST(MAX(COALESCE(up2.total_rankpoint, 0)), 1) * 0.75 FROM user_profile up2 JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true) THEN 'PLATINUM'
            WHEN COALESCE(up.total_rankpoint, 0) >= (SELECT GREATEST(MAX(COALESCE(up2.total_rankpoint, 0)), 1) * 0.50 FROM user_profile up2 JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true) THEN 'GOLD'
            WHEN COALESCE(up.total_rankpoint, 0) >= (SELECT GREATEST(MAX(COALESCE(up2.total_rankpoint, 0)), 1) * 0.25 FROM user_profile up2 JOIN users u2 ON up2.user_id = u2.id WHERE u2.is_join_rank = true) THEN 'SILVER'
            ELSE 'BRONZE' 
        END
        WHERE u.is_join_rank = true
    """;
        jdbcTemplate.update(sql); // 모든 랭킹 참여자 티어 업데이트
    }


}
