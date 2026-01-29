package com.yh2.duckdam.service;

import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.RankingDAO;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.MyRankingResponse;
import com.yh2.duckdam.dto.OverallRankingResponse;
import com.yh2.duckdam.dto.RankingResponse;
import com.yh2.duckdam.entity.User;
import io.jsonwebtoken.Claims;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RankingService {

    private final RankingDAO rankingDAO;
    private final JwtConfig jwtConfig;
    private final UserDAO userDAO;


    public RankingService(JwtConfig jwtConfig, RankingDAO rankingDAO, UserDAO userDAO) {
        this.jwtConfig = jwtConfig;
        this.rankingDAO = rankingDAO;
        this.userDAO = userDAO;
    }

    /** JWT 토큰에서 userId 추출 + 회원 검증 */
    public Long extractUserIdFromToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new RuntimeException("Authorization header required");
        }

        String token = authorizationHeader.substring(7);
        Claims claims = jwtConfig.getTokenClaims(token);
        String strUserId = claims.getSubject();
        Long userId = Long.parseLong(strUserId);

        if (!userDAO.isMember(userId)) {
            throw new RuntimeException("NOUSER");
        }

        return userId;
    }

    /** 전체 랭킹 - 포인트 0 사용자 포함 처리 ✅ */
    public OverallRankingResponse getOverallRanking(Long userId) {
        List<RankingResponse> all = rankingDAO.findOverallTop100();
        RankingResponse my = rankingDAO.findMyRanking(userId);

        // 포인트 0 사용자도 랭킹 참여자로 인정
        if (my == null) {
            throw new RuntimeException("랭킹 정보가 없습니다. 참여 신청하세요.");
        }

        long offset = Math.max(1, (my.getRank() > 0 ? my.getRank() : 1) - 4);
        OverallRankingResponse res = new OverallRankingResponse();
        res.setTop3(all.stream().limit(3).toList()); // 1~3위
        res.setMyRank(my.getRank() > 0 ? my.getRank() : (long) all.size() + 1); // 포인트 0 처리
        res.setOthers(rankingDAO.findOverallAroundMyRank(offset, 9)); // 주변 9명
        res.setTotalParticipants(rankingDAO.countRankUsers()); // 전체 참여자 수

        return res;
    }

    /** 나의 랭킹 (토큰) */
    public MyRankingResponse getMyRankingByToken(String authorizationHeader) {
        Long userId = extractUserIdFromToken(authorizationHeader);
        return getMyRanking(userId);
    }


    public MyRankingResponse getMyRanking(Long userId) {
        RankingResponse my = rankingDAO.findMyRanking(userId);
        if (my == null) {
            throw new RuntimeException("랭킹 정보가 없습니다. 참여 신청하세요.");
        }

        // total 안전 계산
        Long totalObj = rankingDAO.countRankUsers();
        long total = totalObj != null ? totalObj : 0L;

        // myRank primitive로 안전하게 변환
        long myRankVal = (my.getRank() != null && my.getRank() > 0) ? my.getRank() : 1L;

        double topPercent = total > 0
                ? Math.round((double) myRankVal / (double) total * 10000.0) / 100.0
                : 0.0;

        MyRankingResponse res = new MyRankingResponse();
        res.setMyRanking(my);
        res.setTotalUserCount(total);
        res.setTopPercent(topPercent);

        // 다음 순위까지 남은 포인트
        Long nextPointObj = rankingDAO.findNextRankDiff(my.getRank());
        long nextPoint = nextPointObj != null ? nextPointObj : 0L;
        res.setNextRankNeedPoint(nextPoint);

        Long completedObj = rankingDAO.countCompletedSchedules(userId);
        res.setCompletedScheduleCount(completedObj != null ? completedObj : 0L);

        Double successRate = rankingDAO.getAverageSuccessRate(userId);
        res.setAverageSuccessRate(successRate != null ? successRate : 0.0);

        return res;
    }


    /** 랭킹 참여 신청 - 중복 제거 ✅ */
    public void joinRanking(String authorizationHeader) {
        Long userId;
        try {
            userId = extractUserIdFromToken(authorizationHeader);
        } catch (Exception e) {
            throw new RuntimeException("NOUSER");
        }

        User user = userDAO.findById(userId);
        if (Boolean.TRUE.equals(user.getIsJoinRank())) {
            throw new RuntimeException("ALREADYJOINED");
        }

        // ✅ 중복 제거: 1회만 실행
        userDAO.joinRanking(userId);  // users.is_join_rank = true
        // rankingDAO.assignInitialRankPoints(userId);  // user_profile.total_rankpoint 설정
    }
    @Scheduled(cron = "0 0 0 2 * ?")  // 매월 2일 00:00 랭킹포인트 리셋
    public void monthlyResetRanking() {
        rankingDAO.resetAllTotalRankPoints();
    }

    @Scheduled(cron = "0 0 0 * * ?")  // 매일 00:00 (24:00) 매일 티어 업데이트
    public void dailyUpdateTiers() {
        rankingDAO.updateAllTiers();
    }


}
