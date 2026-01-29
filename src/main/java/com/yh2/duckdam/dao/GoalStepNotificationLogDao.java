package com.yh2.duckdam.dao;

import com.yh2.duckdam.dao.GoalStepsDao.NotificationTargetRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class GoalStepNotificationLogDao {

    private final JdbcTemplate jdbcTemplate;

    public Optional<HomeNudgeRow> findTodayNudgeLatest(Long userId) {
        String sql = """
    SELECT l.id, l.goal_id, l.goal_step_id, l.notification_type,
           l.message_text, l.plan_date, l.target_at, l.status
    FROM goal_step_notification_log l
    JOIN goal_steps gs ON gs.id = l.goal_step_id
    WHERE l.user_id = ?
      AND l.plan_date = CURDATE()
      AND l.status IN ('CREATED','SENT','SKIPPED')
      AND l.message_text <> ''
      AND gs.is_completed = 0
    ORDER BY l.id DESC
    LIMIT 1
    """;

        var list = jdbcTemplate.query(sql, (rs, n) -> new HomeNudgeRow(
                rs.getLong("id"),
                rs.getLong("goal_id"),
                rs.getLong("goal_step_id"),
                rs.getString("notification_type"),
                rs.getString("message_text"),
                rs.getDate("plan_date").toLocalDate(),
                rs.getTimestamp("target_at").toLocalDateTime(),
                rs.getString("status")
        ), userId);

        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }


    public boolean exists(long goalStepId, LocalDate planDate, String notificationType) {
        String sql = """
        SELECT COUNT(1)
        FROM goal_step_notification_log
        WHERE goal_step_id = ?
          AND plan_date = ?
          AND notification_type = ?
        """;
        Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, goalStepId, planDate, notificationType);
        return cnt != null && cnt > 0;
    }

    /**
     * ✅ 핵심: UNIQUE( goal_step_id, plan_date, notification_type )에 걸리면 INSERT 자체가 무시됨.
     * @return true면 새로 생성됨(이번 분에만 처리 계속), false면 이미 있어서 스킵해야 함.
     */
    public boolean insertCreatedIfAbsent(
            NotificationTargetRow row,
            LocalDate planDate,
            LocalDateTime targetAt,
            String notificationType,
            String aiMessageMode
    ) {
        String sql = """
        INSERT IGNORE INTO goal_step_notification_log
          (user_id, goal_id, goal_step_id, notification_type, plan_date, target_at, status,
           ai_message_mode, message_text)
        VALUES
          (?, ?, ?, ?, ?, ?, 'CREATED', ?, '')
        """;

        int affected = jdbcTemplate.update(sql,
                row.userId(),
                row.goalId(),
                row.goalStepId(),
                notificationType,
                planDate,
                targetAt,
                aiMessageMode
        );

        return affected == 1; // 1=새로 insert, 0=중복으로 무시
    }

    public void markMessageCreated(long goalStepId, LocalDate planDate, String notificationType, String messageText) {
        String sql = """
        UPDATE goal_step_notification_log
        SET message_text = ?
        WHERE goal_step_id = ?
          AND plan_date = ?
          AND notification_type = ?
        """;
        jdbcTemplate.update(sql, messageText, goalStepId, planDate, notificationType);
    }

    public void markSent(long goalStepId, LocalDate planDate, String notificationType, String fcmMessageId) {
        String sql = """
        UPDATE goal_step_notification_log
        SET status = 'SENT',
            sent_at = NOW(),
            fcm_message_id = ?
        WHERE goal_step_id = ?
          AND plan_date = ?
          AND notification_type = ?
        """;
        jdbcTemplate.update(sql, fcmMessageId, goalStepId, planDate, notificationType);
    }

    public void markFailed(long goalStepId, LocalDate planDate, String notificationType, String reason) {
        String sql = """
        UPDATE goal_step_notification_log
        SET status = 'FAILED',
            fail_reason = ?,
            updated_at = NOW()
        WHERE goal_step_id = ?
          AND plan_date = ?
          AND notification_type = ?
        """;
        jdbcTemplate.update(sql, reason, goalStepId, planDate, notificationType);
    }

    public void markSkipped(long goalStepId, LocalDate planDate, String notificationType, String reason) {
        String sql = """
        UPDATE goal_step_notification_log
        SET status = 'SKIPPED',
            fail_reason = ?,
            updated_at = NOW()
        WHERE goal_step_id = ?
          AND plan_date = ?
          AND notification_type = ?
        """;
        jdbcTemplate.update(sql, reason, goalStepId, planDate, notificationType);
    }

    public Optional<HomeNudgeRow> findTodayNudge(Long userId) {
        String sql = """
        SELECT l.id, l.goal_id, l.goal_step_id, l.notification_type,
               l.message_text, l.plan_date, l.target_at, l.status
        FROM goal_step_notification_log l
        JOIN goal_steps gs ON gs.id = l.goal_step_id
        WHERE l.user_id = ?
          AND l.plan_date = CURDATE()
          AND l.status IN ('CREATED','SENT','SKIPPED')
          AND l.message_text <> ''
          AND gs.is_completed = 0
        ORDER BY
          CASE l.notification_type
            WHEN 'DUE' THEN 1
            WHEN 'LATE' THEN 2
            WHEN 'BEFORE' THEN 3
            ELSE 9
          END,
          l.target_at DESC
        LIMIT 1
        """;

        var list = jdbcTemplate.query(sql, (rs, n) -> new HomeNudgeRow(
                rs.getLong("id"),
                rs.getLong("goal_id"),
                rs.getLong("goal_step_id"),
                rs.getString("notification_type"),
                rs.getString("message_text"),
                rs.getDate("plan_date").toLocalDate(),
                rs.getTimestamp("target_at").toLocalDateTime(),
                rs.getString("status")
        ), userId);

        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }


    /** 메인화면 노출용 DTO */
    public record HomeNudgeRow(
            long id,
            long goalId,
            long goalStepId,
            String notificationType,
            String messageText,
            LocalDate planDate,
            LocalDateTime targetAt,
            String status
    ) {}

    public List<NotificationHistoryRow> findHistory(Long userId, LocalDate date) {
        String sql = """
        SELECT id, goal_id, goal_step_id, notification_type,
               message_text, status, sent_at, fail_reason
        FROM goal_step_notification_log
        WHERE user_id = ?
          AND plan_date = ?
        ORDER BY target_at ASC
        """;

        return jdbcTemplate.query(sql, (rs, n) -> new NotificationHistoryRow(
                rs.getLong("id"),
                rs.getLong("goal_id"),
                rs.getLong("goal_step_id"),
                rs.getString("notification_type"),
                rs.getString("message_text"),
                rs.getString("status"),
                rs.getTimestamp("sent_at") != null
                        ? rs.getTimestamp("sent_at").toLocalDateTime()
                        : null,
                rs.getString("fail_reason")
        ), userId, date);
    }

    public record NotificationHistoryRow(
            long id,
            long goalId,
            long goalStepId,
            String notificationType,
            String messageText,
            String status,
            LocalDateTime sentAt,
            String failReason
    ) {}

    public Long insertCreatedIfAbsentReturnId(
            NotificationTargetRow row,
            LocalDate planDate,
            LocalDateTime targetAt,
            String notificationType,
            String aiMessageMode
    ) {
        String insertSql = """
        INSERT IGNORE INTO goal_step_notification_log
          (user_id, goal_id, goal_step_id, notification_type, plan_date, target_at, status,
           ai_message_mode, message_text)
        VALUES
          (?, ?, ?, ?, ?, ?, 'CREATED', ?, '')
        """;

        int affected = jdbcTemplate.update(insertSql,
                row.userId(),
                row.goalId(),
                row.goalStepId(),
                notificationType,
                planDate,
                targetAt,
                aiMessageMode
        );

        if (affected != 1) return null; // 중복이면 null

        String idSql = """
        SELECT id
        FROM goal_step_notification_log
        WHERE goal_step_id = ?
          AND plan_date = ?
          AND notification_type = ?
        LIMIT 1
        """;

        return jdbcTemplate.queryForObject(idSql, Long.class,
                row.goalStepId(), planDate, notificationType
        );
    }

}
