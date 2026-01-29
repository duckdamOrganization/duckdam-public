package com.yh2.duckdam.controller;

import com.yh2.duckdam.dao.UserFcmTokenDao;
import com.yh2.duckdam.dto.FcmTokenRequest;
import com.yh2.duckdam.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/duckdam/v1/fcm")
public class FcmTokenController {

    private final UserFcmTokenDao userFcmTokenDao;

    @PostMapping("/token")
    public ResponseEntity<?> registerToken(@RequestBody FcmTokenRequest req) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) return ResponseEntity.status(401).body("UNAUTHORIZED");

        String token = (req.getToken() == null) ? null : req.getToken().trim();
        if (token == null || token.isEmpty()) return ResponseEntity.badRequest().body("token is required");

        userFcmTokenDao.upsert(userId, token);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/token")
    public ResponseEntity<?> deleteToken() {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) return ResponseEntity.status(401).body("UNAUTHORIZED");

        userFcmTokenDao.deleteByUserId(userId);
        return ResponseEntity.ok().build();
    }
}
