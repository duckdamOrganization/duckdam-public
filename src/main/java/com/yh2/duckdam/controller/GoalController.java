package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.GoalStepSuccessPercentResponse;
import com.yh2.duckdam.dto.RecommendGoalResponse;
import com.yh2.duckdam.dto.SearchEndScheduleRequest;
import com.yh2.duckdam.dto.SearchEndScheduleResponse;
import com.yh2.duckdam.filter.JwtAuthenticationFilter;
import com.yh2.duckdam.service.GoalService;
import com.yh2.duckdam.service.GoalStepPredictionService;
import org.slf4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.time.Duration;

@RestController
public class GoalController
{
    private static final Logger log = org.slf4j.LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    GoalService goalService;
    private final GoalStepPredictionService service;
    public GoalController(GoalService goalService, GoalStepPredictionService service)
    {
        this.goalService = goalService;
        this.service = service;
    }

    @GetMapping("/duckdam/v1/recommendgoal")
    public ResponseEntity<? extends Object> recommendGoal(@RequestHeader("Authorization") String token)
    {
        try
        {
            RecommendGoalResponse response = goalService.recommendGoal(token);
            return ResponseEntity.status(200).body(response);
        } catch (Exception e)
        {
            if(e.getMessage() != null && e.getMessage().equals("NO_USER"))
            {
                return ResponseEntity.status(401).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }

    @PostMapping("/duckdam/v1/searchendschedule")
    public ResponseEntity<?> searchEndSchedule(
            @RequestBody SearchEndScheduleRequest request,
            @RequestHeader("Authorization") String token) {

        try {
            SearchEndScheduleResponse response = goalService.searchEndSchedule(token, request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            if ("NO_USER".equals(e.getMessage())) {
                return ResponseEntity.status(401).build();
            }
            return ResponseEntity.status(400).build();
        }
    }

    @PostMapping("/duckdam/v1/{goalId}/addSameGoal")
    public ResponseEntity<Void> addSameGoal(
            @RequestHeader("Authorization") String token,
            @PathVariable Long goalId
    ) {
        try {
            goalService.addSameGoal(token, goalId);
            return ResponseEntity.ok().build();   //  200
        } catch (Exception e) {
            return ResponseEntity.badRequest().build(); //  400
        }
    }

    @GetMapping("/duckdam/v1/goal-steps/{stepId}/success-percent")
    public ResponseEntity<GoalStepSuccessPercentResponse> getSuccessPercent(
            @PathVariable long stepId
    ) {
        log.info("CONTROLLER HIT: stepId={}", stepId);

        try {
            // ✅ SecurityContext에서 userId 추출
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            log.info("Authentication: {}", authentication);

            if (authentication == null || authentication.getPrincipal() == null) {
                log.error("❌ No authentication in SecurityContext");
                return ResponseEntity.status(401).build();
            }

            Long userId = Long.parseLong(authentication.getPrincipal().toString());
            log.info("✅ userId from SecurityContext: {}", userId);

            // ✅ Mono를 block()으로 동기 처리 (타임아웃 10초)
            GoalStepSuccessPercentResponse response = service.predictSuccessPercent(stepId, userId)
                    .doOnNext(r -> log.info("✅ Success response: {}", r))
                    .doOnError(e -> log.error("❌ Error in prediction", e))
                    .block(Duration.ofSeconds(10));

            if (response == null) {
                log.error("❌ Response is null after blocking");
                return ResponseEntity.status(500).build();
            }

            log.info("✅ Returning response: {}", response);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Exception in getSuccessPercent", e);
            if ("NO_USER".equals(e.getMessage())) {
                return ResponseEntity.status(401).build();
            }
            return ResponseEntity.status(500).build();
        }
    }
}
