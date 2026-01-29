package com.yh2.duckdam.service;

import com.yh2.duckdam.config.JwtTokenProvider;
import com.yh2.duckdam.dao.PlanDao;
import com.yh2.duckdam.dto.PlandetailResponse;
import com.yh2.duckdam.entity.Plandetail;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanService {

    private final PlanDao planDao;
    private final JwtTokenProvider jwtTokenProvider;

    public PlandetailResponse getPlanDetailsByGoalId(Long goalId, String jwtToken) {
        // 1. 토큰에서 userId 추출
        Long userId = extractUserIdFromToken(jwtToken);

        log.info("사용자 {}가 목표 {} 조회 시도", userId, goalId);

        // 2. DB에서 plan 조회
        List<Plandetail> planDetails = planDao.findByGoalIdAndUserId(goalId, userId);

        // 3. 데이터가 없는 경우
        if (planDetails.isEmpty()) {
            log.warn("사용자 {}의 목표 {}에 대한 계획이 없음", userId, goalId);
            throw new SecurityException("해당 목표에 대한 권한이 없거나 계획이 존재하지 않습니다.");
        }

        // 4. DTO 변환
        List<PlandetailResponse.StepInfo> stepInfos = planDetails.stream()
                .map(this::convertToStepInfo)
                .collect(Collectors.toList());

        // 5. tag는 첫 번째 planDetail에서 가져옴 (모든 step이 같은 goal에 속하므로 동일한 tag)
        String tag = planDetails.get(0).getTag();

        return PlandetailResponse.builder()
                .goalId(goalId)
                .tag(tag)  // ✅ tag 추가!
                .steps(stepInfos)
                .build();
    }

    private Long extractUserIdFromToken(String jwtToken) {
        try {
            Claims claims = jwtTokenProvider.getClaims(jwtToken);

            if (claims == null) {
                log.error("Claims가 null입니다");
                throw new IllegalArgumentException("유효하지 않은 토큰입니다");
            }

            String subject = claims.getSubject();

            if (subject == null || subject.trim().isEmpty()) {
                log.error("토큰의 subject가 비어있습니다");
                throw new IllegalArgumentException("토큰에 사용자 정보가 없습니다");
            }

            return Long.parseLong(subject);

        } catch (ExpiredJwtException e) {
            log.error("만료된 토큰: {}", e.getMessage());
            throw new IllegalArgumentException("만료된 토큰입니다", e);

        } catch (JwtException e) {
            log.error("JWT 파싱 실패: {}", e.getMessage());
            throw new IllegalArgumentException("유효하지 않은 토큰입니다", e);

        } catch (NumberFormatException e) {
            log.error("userId 파싱 실패: {}", e.getMessage());
            throw new IllegalArgumentException("토큰의 사용자 ID 형식이 잘못되었습니다", e);
        }
    }

    private PlandetailResponse.StepInfo convertToStepInfo(Plandetail entity) {
        return PlandetailResponse.StepInfo.builder()
                .id(entity.getId())
                .stepTitle(entity.getStepTitle())
                .stepContent(entity.getStepContent())
                .whenText(entity.getWhenText())
                .scheduledTime(entity.getScheduledTime())
                .difficulty(entity.getDifficulty())
                .rewardPoint(entity.getRewardPoint())
                .build();
    }
}