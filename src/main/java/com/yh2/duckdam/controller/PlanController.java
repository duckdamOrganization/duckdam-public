package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.PlandetailResponse;
import com.yh2.duckdam.service.PlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/duckdam/v1/plan")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    @GetMapping("/{goal_id}")
    public ResponseEntity<PlandetailResponse> getPlanDetails(
            @PathVariable("goal_id") Long goalId,
            @RequestHeader(value = "Authorization", required = false) String token) {

        // 1. 토큰 존재 여부 체크
        if (token == null || token.trim().isEmpty()) {
            log.warn("토큰이 제공되지 않음");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        // 2. Bearer 형식 체크
        if (!token.startsWith("Bearer ")) {
            log.warn("잘못된 토큰 형식: {}", token.substring(0, Math.min(20, token.length())));
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        try {
            String jwtToken = token.substring(7).trim();

            // 3. 서비스 레이어 호출
            PlandetailResponse response = planService.getPlanDetailsByGoalId(goalId, jwtToken);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            // 토큰 파싱 실패, 유효하지 않은 토큰
            log.error("토큰 검증 실패: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .build();

        } catch (SecurityException e) {
            // 권한 없음 (다른 사용자의 goal 접근 시도)
            log.error("권한 없음: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .build();

        } catch (Exception e) {
            // 기타 서버 오류
            log.error("서버 오류 발생", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }
}