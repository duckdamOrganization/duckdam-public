package com.yh2.duckdam.controller;

import com.yh2.duckdam.service.SocialService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/duckdam/v1/auth")
public class SocialAuthController {
    private final SocialService socialService;

    public SocialAuthController(SocialService socialService) {
        this.socialService = socialService;
    }

    @PostMapping("/{provider}")
    public ResponseEntity<?> auth(@PathVariable String provider, @RequestBody Map<String, String> body) {
        String code = body.get("code");
        String redirectUri = body.get("redirectUri");
        String token;
        try {
            if ("google".equalsIgnoreCase(provider)) {
                token = socialService.authenticateWithGoogle(code, redirectUri);
            } else if ("kakao".equalsIgnoreCase(provider)) {
                token = socialService.authenticateWithKakao(code, redirectUri);
            } else {
                return ResponseEntity.badRequest().body(Map.of("error", "unsupported_provider"));
            }
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
        return ResponseEntity.ok(Map.of("token", token));
    }
}

