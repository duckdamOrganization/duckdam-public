package com.yh2.duckdam.dto;

import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class MyRankingResponse {
    private RankingResponse myRanking;
    private Long totalUserCount;
    private Double topPercent;
    private Long nextRankNeedPoint;
    private Long completedScheduleCount;
    private Double averageSuccessRate;

    // 모든 getter/setter
    public RankingResponse getMyRanking() { return myRanking; }
    public void setMyRanking(RankingResponse myRanking) { this.myRanking = myRanking; }
    public Long getTotalUserCount() { return totalUserCount; }
    public void setTotalUserCount(Long totalUserCount) { this.totalUserCount = totalUserCount; }
    public Double getTopPercent() { return topPercent; }
    public void setTopPercent(Double topPercent) { this.topPercent = topPercent; }
    public Long getNextRankNeedPoint() { return nextRankNeedPoint; }
    public void setNextRankNeedPoint(Long nextRankNeedPoint) { this.nextRankNeedPoint = nextRankNeedPoint; }
    public Long getCompletedScheduleCount() { return completedScheduleCount; }
    public void setCompletedScheduleCount(Long completedScheduleCount) { this.completedScheduleCount = completedScheduleCount; }
    public Double getAverageSuccessRate() { return averageSuccessRate; }
    public void setAverageSuccessRate(Double averageSuccessRate) { this.averageSuccessRate = averageSuccessRate; }

    @Override
    public String toString() {
        return "MyRankingResponse{" +
                "myRanking=" + myRanking +
                ", totalUserCount=" + totalUserCount +
                ", topPercent=" + topPercent +
                ", nextRankNeedPoint=" + nextRankNeedPoint +
                ", completedScheduleCount=" + completedScheduleCount +
                ", averageSuccessRate=" + averageSuccessRate +
                '}';
    }
    private static class SimpleRankingRowMapper implements RowMapper<RankingResponse> {
        @Override
        public RankingResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
            RankingResponse r = new RankingResponse();
            r.setUserId(rs.getLong("userid"));
            r.setNickname(rs.getString("nickname"));
            r.setScore(rs.getLong("score"));
            r.setRank(rs.getLong("rnk"));
            try { r.setTier(rs.getString("tier")); } catch (SQLException ignored) {}
            return r;
        }
    }

}
