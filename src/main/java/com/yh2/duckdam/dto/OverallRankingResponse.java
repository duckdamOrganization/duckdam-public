package com.yh2.duckdam.dto;

import java.util.List;

public class OverallRankingResponse {
    private List<RankingResponse> top3;         // 무조건 1~3위
    private Long myRank;                        // 8위 (하이라이트)
    private List<RankingResponse> others;       // 주변 랭킹 4~12위
    private Long totalParticipants;             // 전체 인원 수

    // 모든 getter/setter
    public List<RankingResponse> getTop3() { return top3; }
    public void setTop3(List<RankingResponse> top3) { this.top3 = top3; }
    public Long getMyRank() { return myRank; }
    public void setMyRank(Long myRank) { this.myRank = myRank; }
    public List<RankingResponse> getOthers() { return others; }
    public void setOthers(List<RankingResponse> others) { this.others = others; }
    public Long getTotalParticipants() { return totalParticipants; }
    public void setTotalParticipants(Long totalParticipants) { this.totalParticipants = totalParticipants; }

    @Override
    public String toString() {
        return "OverallRankingResponse{" +
                "top3.size=" + (top3 != null ? top3.size() : 0) +
                ", myRank=" + myRank +
                ", others.size=" + (others != null ? others.size() : 0) +
                ", totalParticipants=" + totalParticipants +
                '}';
    }
}
