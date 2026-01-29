package com.yh2.duckdam.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class RankingBatchDAO {

    private final JdbcTemplate jdbcTemplate;

    public RankingBatchDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private String fmt(LocalDate date) {
        return date.format(DateTimeFormatter.ISO_DATE);
    }

    /**
     * 매월 2일 00:00 실행 - 랭킹 포인트 리셋 & 재계산 & 티어 업데이트
     * cron: 초 분 시 일 월 요일 (매월 2일 00:00)
     */
    @Scheduled(cron = "0 0 0 2 * ?")
    public void updateMonthlyPointAndTier() {
        LocalDate start = LocalDate.now().minusMonths(1).withDayOfMonth(1);  // 지난달 1일
        LocalDate end = LocalDate.now().withDayOfMonth(1).minusDays(1);      // 지난달 말일

        // 1. 랭킹 참여자(is_join_rank=true) total_rankpoint = 0 초기화
        String resetSql = """
            UPDATE user_profile up 
            JOIN users u ON up.user_id = u.id 
            SET up.total_rankpoint = 0 
            WHERE u.is_join_rank = true
            """;
        jdbcTemplate.update(resetSql);

        // 2. 지난달 완료된 goalsteps rewardpoint 합계로 업데이트
        String pointSql = """
            UPDATE user_profile up 
            JOIN (
                SELECT g.user_id, COALESCE(SUM(gs.reward_point), 0) AS point
                FROM goal_steps gs
                JOIN goals g ON gs.goal_id = g.id
                JOIN users u ON g.user_id = u.id 
                WHERE gs.completed_at BETWEEN ? AND ?
                  AND gs.is_completed = true
                  AND u.is_join_rank = true 
                GROUP BY g.user_id
            ) p ON up.user_id = p.user_id 
            SET up.total_rankpoint = p.point
            """;
        jdbcTemplate.update(pointSql, fmt(start), fmt(end));

        // 3. 티어 재계산 (상위 퍼센트 기준)
        String tierSql = """
            UPDATE user_profile up 
            JOIN (
                SELECT user_id, 
                       NTILE(10) OVER (ORDER BY total_rankpoint DESC) as percentile_rank
                FROM user_profile 
                WHERE total_rankpoint > 0
            ) r ON up.user_id = r.user_id 
            SET up.tier = CASE 
                WHEN r.percentile_rank = 1 THEN 'DIAMOND'    -- 상위 10%
                WHEN r.percentile_rank = 2 THEN 'PLATINUM'   -- 10~20%
                WHEN r.percentile_rank <= 5 THEN 'GOLD'      -- 20~50%
                WHEN r.percentile_rank <= 7 THEN 'SILVER'    -- 50~70%
                ELSE 'BRONZE' END
            """;
        jdbcTemplate.update(tierSql);

        // 로그 (운영 시 로깅 추가 추천)
        System.out.println("랭킹 배치 완료: " + start + " ~ " + end);
    }
}
