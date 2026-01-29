package com.yh2.duckdam.controller;

import com.yh2.duckdam.dao.GoalStepNotificationLogDao;
import com.yh2.duckdam.dao.GoalStepNotificationLogDao.HomeNudgeRow;
import com.yh2.duckdam.dao.GoalsDao;
import com.yh2.duckdam.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
@RequestMapping("/duckdam/v1/home")
public class HomeNudgeController {

    private final GoalStepNotificationLogDao logDao;
    private final GoalsDao goalsDao;

    @GetMapping("/nudge")
    public Map<String, Object> getHomeNudge() {
        Long userId = SecurityUtil.getCurrentUserId();

        Optional<HomeNudgeRow> nudge = logDao.findTodayNudgeLatest(userId);
        if (nudge.isPresent()) {
            HomeNudgeRow row = nudge.get();
            return Map.of(
                    "exists", true,
                    "messageText", row.messageText(),
                    "goalId", row.goalId(),
                    "goalStepId", row.goalStepId(),
                    "notificationType", row.notificationType(),
                    "planDate", row.planDate().toString(),
                    "targetAt", row.targetAt().toString(),
                    "status", row.status()
            );
        }

        boolean hasGoal = goalsDao.existsByUserId(userId);

        if (!hasGoal) {
            return Map.of(
                    "exists", false,
                    "messageText", "아직 계획이 하나도 없어.\n아래 + 버튼 눌러서 첫 목표부터 만들어보자, 꽥!"
            );
        }

        return Map.of(
                "exists", false,
                "messageText", "오늘은 아직 알림이 없어.\n그래도 계획은 있으니 미리 준비해두자, 꽥!"
        );
    }

}
