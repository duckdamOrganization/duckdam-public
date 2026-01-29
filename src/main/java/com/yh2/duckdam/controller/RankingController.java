package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.MyRankingResponse;
import com.yh2.duckdam.dto.OverallRankingResponse;
import com.yh2.duckdam.service.RankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/duckdam/v1")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    /**
     * API: GET /duckdam/v1/rankings?type=overall|me
     * Authorization: Bearer 토큰 (필수)
     */
    @GetMapping("/rankings")
    public ResponseEntity<?> getRankings(
            @RequestParam String type,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        try {
            // JWT에서 userId 추출
            Long userId = rankingService.extractUserIdFromToken(authorization);

            return switch (type.toLowerCase()) {
                case "overall" -> ResponseEntity.ok(rankingService.getOverallRanking(userId));
                case "me" -> ResponseEntity.ok(rankingService.getMyRankingByToken(authorization));
                default -> ResponseEntity.badRequest().body(Map.of("error", "type must be overall or me"));
            };
        } catch (RuntimeException e) {
            String errorMsg = switch (e.getMessage()) {
                case "NOUSER" -> "회원 정보가 없습니다.";  // ✅ "NO_USER" → "NOUSER" 일치
                case "Authorization header required" -> "Authorization 헤더가 필요합니다.";
                default -> e.getMessage();
            };
            return ResponseEntity.badRequest().body(Map.of("error", errorMsg));
        }
    }

    /**
     * API: PUT /duckdam/v1/joinranking
     * Authorization: Bearer 토큰 (필수)
     * 랭킹 참여 신청 - 1회만 가능
     */
    @PutMapping("/joinranking")
    public ResponseEntity<?> joinRanking(@RequestHeader("Authorization") String authorization) {
        try {
            rankingService.joinRanking(authorization);
            return ResponseEntity.status(200)
                    .body(Map.of("message", "랭킹 참여 신청이 완료되었습니다."));
        } catch (RuntimeException e) {
            return switch (e.getMessage()) {
                case "NOUSER" -> ResponseEntity.status(401)
                        .body(Map.of("error", "회원 정보가 없습니다."));
                case "ALREADYJOINED" -> ResponseEntity.status(400)
                        .body(Map.of("error", "이미 랭킹에 참여했습니다."));
                default -> ResponseEntity.status(400)
                        .body(Map.of("error", e.getMessage()));
            };
        }
    }
}
