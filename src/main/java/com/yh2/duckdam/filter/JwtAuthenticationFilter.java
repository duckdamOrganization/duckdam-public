package com.yh2.duckdam.filter;

import com.yh2.duckdam.config.JwtConfig;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Date;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtConfig jwtConfig;
    private static final Logger log = org.slf4j.LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();
        String bearerToken = request.getHeader("Authorization");

        // ✅ 디버깅 로그 추가
        log.info("==========================================");
        log.info("Filter processing URI: {}", uri);
        log.info("Authorization header: {}", bearerToken);
        log.info("==========================================");

        // ✅ 기존 구조 유지 (goal-steps 예외 처리 제거됨)
        if (uri.equals("/duckdam/v1/signup")
                || uri.equals("/duckdam/v1/login")
                || uri.equals("/duckdam/v1/borders/put")
                || uri.equals("/health")
                || uri.startsWith("/duckdam/v1/auth/")
                || uri.equals("/duckdam/v1/email/send")
                || uri.equals("/duckdam/v1/email/verify")
                || uri.equals("/duckdam/v1/check-email")
                || uri.equals("/duckdam/v1/check-nickname")
                || uri.startsWith("/oauth2")
                || uri.startsWith("/login/oauth2")
                || uri.startsWith("/login")
                || uri.startsWith("/error")) {

            log.info("URI is in exception list - skipping JWT validation");
            filterChain.doFilter(request, response);
            return;
        }

        if (bearerToken == null || bearerToken.isEmpty() || !bearerToken.startsWith("Bearer ")) {
            log.error("❌ REJECT: Missing or invalid Authorization header");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String token = bearerToken.substring(7);
        log.info("Extracted token: {}...", token.substring(0, Math.min(20, token.length())));

        Claims claims;
        try {
            claims = jwtConfig.getTokenClaims(token);
            log.info("✅ Token parsed successfully, subject: {}", claims.getSubject());
        } catch (Exception e) {
            log.error("❌ REJECT: Token parsing failed", e);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        Date expiration = claims.getExpiration();
        if (expiration != null && expiration.before(new Date())) {
            log.error("❌ REJECT: Token expired. Expiration: {}, Now: {}", expiration, new Date());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        claims.getSubject(),
                        null,
                        null
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        log.info("✅ Authentication set in SecurityContext for userId: {}", claims.getSubject());
        log.info("==========================================");

        filterChain.doFilter(request, response);
    }
}