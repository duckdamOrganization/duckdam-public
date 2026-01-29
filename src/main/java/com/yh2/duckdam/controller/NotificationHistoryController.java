package com.yh2.duckdam.controller;

import com.yh2.duckdam.dao.GoalStepNotificationLogDao;
import com.yh2.duckdam.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/duckdam/v1/notifications")
public class NotificationHistoryController {

    private final GoalStepNotificationLogDao logDao;

    @GetMapping
    public Map<String, Object> history(@RequestParam(required = false) String date) {
        Long userId = SecurityUtil.getCurrentUserId();

        LocalDate target = (date == null || date.isBlank())
                ? LocalDate.now()
                : LocalDate.parse(date);

        return Map.of(
                "date", target.toString(),
                "items", logDao.findHistory(userId, target)
        );
    }
}
