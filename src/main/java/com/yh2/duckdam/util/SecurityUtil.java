package com.yh2.duckdam.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtil {

    private SecurityUtil() {}

    public static Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;

        Object principal = auth.getPrincipal();

        // 케이스1) principal이 Long
        if (principal instanceof Long l) return l;

        // 케이스2) principal이 String("123")
        if (principal instanceof String s) {
            try { return Long.parseLong(s); } catch (NumberFormatException ignored) {}
        }

        // 케이스3) name에 userId가 들어간 경우
        try { return Long.parseLong(auth.getName()); } catch (Exception ignored) {}

        return null;
    }
}
