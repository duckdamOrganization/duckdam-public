// 파일: com.yh2.duckdam.dao.GoalsDao
package com.yh2.duckdam.dao;

import com.yh2.duckdam.entity.EndSchedule;
import com.yh2.duckdam.entity.Goals;
import com.yh2.duckdam.entity.RecommendGoal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class GoalsDao {

    private final JdbcTemplate jdbcTemplate;

    public GoalsDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ✅ category 파라미터 추가
    public Long insertGoal(Long userId,
                           String title,
                           String category,         // ✅ 추가
                           LocalDate startDate,
                           LocalDate endDate,
                           String status,
                           Long sourceConversationId) {

        String sql = """
            INSERT INTO goals
            (
              user_id,
              title,
              category,
              start_date,
              end_date,
              status,
              source_conversation_id,
              created_at,
              updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        LocalDateTime now = LocalDateTime.now();

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId);
            ps.setString(2, title);
            ps.setString(3, category); // ✅ 추가
            ps.setObject(4, startDate);
            ps.setObject(5, endDate);
            ps.setString(6, status == null ? "ACTIVE" : status);
            ps.setObject(7, sourceConversationId);
            ps.setObject(8, now);
            ps.setObject(9, now);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) throw new IllegalStateException("goals insert 실패");
        return key.longValue();
    }

    public List<RecommendGoal> recommendGoal(Integer userAge, String gender) {
        String sql = "select * from recommended_goal rg \n" +
                "where rg.age = ? and rg.gender = ?;";
        return jdbcTemplate.query(sql, new RecommendGoalRowMapper(), userAge, gender);
    }

    public List<EndSchedule> searchEndSchedule(Long userId, int page, int size, String searchCondition) {
        String baseSql =
                "SELECT g.title AS `goal title`, gs.step_title AS `step title`,\n" +
                        "       c.image_url AS `image`, c.comment, c.ai_comment AS `ai comment`,\n" +
                        "       c.tags, gs.reward_point AS `point`, gs.completed_at AS `completed at`,\n" +
                        "       gs.difficulty AS `difficulty`, c.duck_type AS 'duckType'\n" +
                        "FROM certifications c\n" +
                        "JOIN goals g ON g.id = c.goal_id\n" +
                        "JOIN goal_steps gs ON gs.id = c.goal_steps_id\n" +
                        "WHERE c.user_id = ? %s\n" +
                        "ORDER BY gs.completed_at DESC\n" +
                        "LIMIT ? OFFSET ?";

        String finalSql = String.format(baseSql, searchCondition);
        int offset = (page - 1) * size;

        return jdbcTemplate.query(finalSql, new endscheduleRowMapper(),  // ← RowMapper도 수정 필요
                userId, size, offset);
    }

    // 총 개수 조회 메서드 추가
    public long countEndSchedule(Long userId, String searchCondition)
    {
        String countSql =
                "SELECT COUNT(*) FROM certifications c\n" +
                        "JOIN goals g ON g.id = c.goal_id\n" +
                        "JOIN goal_steps gs ON gs.id = c.goal_steps_id\n" +
                        "WHERE c.user_id = ? %s";

        String finalCountSql = String.format(countSql, searchCondition);
        return jdbcTemplate.queryForObject(finalCountSql, Long.class, userId);
    }

    public Goals getGoal(Long userId, Long goalId) {

        String sql = "SELECT *\n" +
                "from goals\n" +
                "where user_id = ? and id = ?;";

        return jdbcTemplate.queryForObject(sql, new GoalRowMapper(), userId, goalId);

    }

    public Long insertSameGoal(Long userId, String title, String category, LocalDate newStart, LocalDate newEnd, Long sourceConversationId) {

        String sql = """
        INSERT INTO goals
        (user_id, title, category, status, source_conversation_id, start_date, end_date)
        VALUES (?, ?, ?, 'ACTIVE', ?, ?, ?)
    """;
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(con -> {
            PreparedStatement ps =
                    con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            ps.setLong(1, userId);
            ps.setString(2, title);
            ps.setString(3, category);
            ps.setLong(4, sourceConversationId);
            ps.setObject(5, newStart);
            ps.setObject(6, newEnd);
            return ps;
        }, keyHolder);

        return keyHolder.getKey().longValue();
    }

    public boolean existsByUserId(Long userId) {
        Integer cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM goals WHERE user_id = ?",
                Integer.class,
                userId
        );
        return cnt != null && cnt > 0;
    }


    private class RecommendGoalRowMapper implements RowMapper<RecommendGoal> {
        @Override
        public RecommendGoal mapRow(ResultSet rs, int rowNum) throws SQLException {
            RecommendGoal recommendGoal = new RecommendGoal();
            recommendGoal.setId(rs.getLong("id"));
            recommendGoal.setAge(rs.getInt("age"));
            recommendGoal.setGender(rs.getString("gender"));
            recommendGoal.setPopulation(rs.getLong("population"));
            return recommendGoal;
        }
    }

    private class endscheduleRowMapper implements RowMapper<EndSchedule> {
        @Override
        public EndSchedule mapRow(ResultSet rs, int rowNum) throws SQLException {
            EndSchedule endSchedule = new EndSchedule();
            endSchedule.setGoalTitle(rs.getString("goal title"));
            endSchedule.setStepTitle(rs.getString("step title"));
            endSchedule.setImgUrl(rs.getString("image"));
            endSchedule.setComment(rs.getString("comment"));
            endSchedule.setAiComment(rs.getString("ai comment"));
            endSchedule.setTags(rs.getString("tags"));
            endSchedule.setPoint(rs.getInt("point"));
            endSchedule.setDifficulty(rs.getString("difficulty"));
            endSchedule.setDuckType(rs.getInt("duckType"));
            endSchedule.setCompletedAt(rs.getString("completed at"));
            return endSchedule;
        }
    }

    private class GoalRowMapper implements RowMapper<Goals> {
        @Override
        public Goals mapRow(ResultSet rs, int rowNum) throws SQLException {
            Goals goals = new Goals();
            goals.setId(rs.getLong("id"));
            goals.setUserId(rs.getLong("user_id"));
            goals.setTitle(rs.getString("title"));
            goals.setCategory(rs.getString("category"));
            goals.setStatus(rs.getString("status"));
            goals.setSourceConversationId(rs.getLong("source_conversation_id"));
            goals.setStartDate(rs.getObject("start_date", LocalDate.class));
            goals.setEndDate(rs.getObject("end_date", LocalDate.class));
            goals.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
            goals.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
            return goals;
        }
    }
}
