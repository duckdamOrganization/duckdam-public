package com.yh2.duckdam.dto;

public class RankingResponse {
    private Long userId;
    private String nickname;
    private Long score;         // 3170P
    private Long rank;          // 8위
    private String tier;        // PLATINUM
    private String borderImageUrl; // 테두리 이미지

    // 모든 getter/setter
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public Long getScore() { return score; }
    public void setScore(Long score) { this.score = score; }
    public Long getRank() { return rank; }
    public void setRank(Long rank) { this.rank = rank; }
    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }
    public String getBorderImageUrl() { return borderImageUrl; }
    public void setBorderImageUrl(String borderImageUrl) { this.borderImageUrl = borderImageUrl; }

    @Override
    public String toString() {
        return "RankingResponse{" +
                "userId=" + userId +
                ", nickname='" + nickname + '\'' +
                ", score=" + score +
                ", rank=" + rank +
                ", tier='" + tier + '\'' +
                '}';
    }
}
