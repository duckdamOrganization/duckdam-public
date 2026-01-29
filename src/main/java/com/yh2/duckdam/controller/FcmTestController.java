package com.yh2.duckdam.controller;

import com.yh2.duckdam.dao.UserFcmTokenDao;
import com.yh2.duckdam.service.FcmService;
import com.yh2.duckdam.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/duckdam/v1/fcm")
public class FcmTestController {

    private final UserFcmTokenDao tokenDao;
    private final FcmService fcmService;

    @PostMapping("/test")
    public ResponseEntity<?> testPush(
            @RequestParam(defaultValue = "Duckdam") String title,
            @RequestParam(defaultValue = "test message") String body
    ) throws Exception {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) return ResponseEntity.status(401).body("UNAUTHORIZED");

        String token = tokenDao.findTokenByUserId(userId);
        if (token == null) return ResponseEntity.badRequest().body("등록된 FCM 토큰 없음");

        String messageId = fcmService.sendToToken(token, title, body);
        return ResponseEntity.ok(messageId);
    }
}
