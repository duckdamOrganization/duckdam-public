package com.yh2.duckdam.service;

import com.yh2.duckdam.client.MlClient;
import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.GoalStepPredictionDao;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.GoalStepFeatureRow;
import com.yh2.duckdam.dto.GoalStepSuccessPercentResponse;
import com.yh2.duckdam.dto.MlPredictRequest;
import com.yh2.duckdam.filter.JwtAuthenticationFilter;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class GoalStepPredictionService {

    private static final String MODEL_VERSION = "logreg-cal-sigmoid-v1";

    private final GoalStepPredictionDao dao;
    private final MlClient mlClient;
    private final UserDAO userDAO;
    private static final Logger log = org.slf4j.LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    // ✅ token 대신 userId를 직접 받음 (Filter가 이미 검증했으므로)
    public Mono<GoalStepSuccessPercentResponse> predictSuccessPercent(long stepId, Long userId) {
        log.info("=== predictSuccessPercent called ===");
        log.info("stepId: {}, userId: {}", stepId, userId);

        // ✅ userId 유효성 검증
        if (!userDAO.isMember(userId)) {
            return Mono.error(new RuntimeException("NO_USER"));
        }

        GoalStepFeatureRow row = dao.findFeatures(stepId);

        int commentLevel = mapCommentLevel(row.comment());
        int durationDays = calcDurationDays(row.startDate(), row.endDate());
        int scheduledHour = (row.scheduledHour() == null) ? 0 : row.scheduledHour();
        int difficultyLevel = mapDifficultyLevel(row.difficulty());

        MlPredictRequest req = new MlPredictRequest(
                row.age(),
                normalizeGender(row.gender()),
                commentLevel,
                row.category(),
                difficultyLevel,
                row.rewardPoint(),
                scheduledHour,
                row.stepOrder(),
                durationDays,
                safeText(row.goalTitle()),
                safeText(row.stepContent())
        );

        log.info("before calling mlClient.predict, stepId={}", stepId);

        return mlClient.predict(req)
                .map(res -> new GoalStepSuccessPercentResponse(
                        stepId,
                        res.success_probability(),
                        res.success_percent(),
                        MODEL_VERSION
                ));
    }

    private String safeText(String s) {
        return (s == null) ? "" : s;
    }

    private String normalizeGender(String gender) {
        if (gender == null) return "U";
        String g = gender.trim().toUpperCase();
        if (g.equals("M") || g.equals("F")) return g;
        if (g.equals("남") || g.equals("MALE")) return "M";
        if (g.equals("여") || g.equals("FEMALE")) return "F";
        return "U";
    }

    private int mapCommentLevel(String comment) {
        if (comment == null) return 3;
        return switch (comment) {
            case "매우 나태함" -> 1;
            case "나태함" -> 2;
            case "보통" -> 3;
            case "성실함" -> 4;
            case "매우 성실함" -> 5;
            default -> 3;
        };
    }

    private int calcDurationDays(java.time.LocalDate start, java.time.LocalDate end) {
        long days = ChronoUnit.DAYS.between(start, end);
        return (int) Math.max(0, days);
    }

    private int mapDifficultyLevel(String difficulty) {
        if (difficulty == null) return 3;
        return switch (difficulty.trim().toUpperCase()) {
            case "EASY" -> 1;
            case "NORMAL" -> 2;
            case "HARD" -> 3;
            default -> 2;
        };
    }
}
