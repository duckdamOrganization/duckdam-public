package com.yh2.duckdam.service;

import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.entity.User;
import com.yh2.duckdam.util.HttpClientUtil;
import com.yh2.duckdam.config.JwtConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SocialService {
    private final UserDAO userDAO;
    private final JwtConfig jwtConfig;
    private final String googleClientId;
    private final String googleClientSecret;
    private final String kakaoClientId;
    private final String kakaoClientSecret;

    public SocialService(UserDAO userDAO, JwtConfig jwtConfig,
                         @Value("${oauth.google.clientId:}") String googleClientId,
                         @Value("${oauth.google.clientSecret:}") String googleClientSecret,
                         @Value("${oauth.kakao.clientId:}") String kakaoClientId,
                         @Value("${oauth.kakao.clientSecret:}") String kakaoClientSecret) {
        this.userDAO = userDAO;
        this.jwtConfig = jwtConfig;
        this.googleClientId = googleClientId;
        this.googleClientSecret = googleClientSecret;
        this.kakaoClientId = kakaoClientId;
        this.kakaoClientSecret = kakaoClientSecret;
    }

    @SuppressWarnings("unchecked")
    public String authenticateWithGoogle(String code, String redirectUri) {
        // 1. code -> access_token
        Map<String, Object> tokenResp = HttpClientUtil.postForm("https://oauth2.googleapis.com/token",
                Map.of("code", code,
                        "client_id", googleClientId,
                        "client_secret", googleClientSecret,
                        "redirect_uri", redirectUri,
                        "grant_type", "authorization_code"));

        if (tokenResp == null || !tokenResp.containsKey("access_token")) {
            throw new RuntimeException("google token error");
        }
        String accessToken = tokenResp.get("access_token").toString();

        Map<String, Object> profile = HttpClientUtil.getWithAuth("https://www.googleapis.com/oauth2/v3/userinfo", accessToken);
        if (profile == null || !profile.containsKey("sub")) throw new RuntimeException("google profile error");

        String providerId = profile.get("sub").toString();
        String email = profile.getOrDefault("email", "").toString();
        String nickname = profile.getOrDefault("name", "").toString();

        return processSocialLogin("google", providerId, email, nickname);
    }

    @SuppressWarnings("unchecked")
    public String authenticateWithKakao(String code, String redirectUri) {
        Map<String, Object> tokenResp = HttpClientUtil.postForm("https://kauth.kakao.com/oauth/token",
                Map.of("code", code,
                        "client_id", kakaoClientId,
                        "client_secret", kakaoClientSecret,
                        "redirect_uri", redirectUri,
                        "grant_type", "authorization_code"));

        if (tokenResp == null || !tokenResp.containsKey("access_token")) {
            throw new RuntimeException("kakao token error");
        }
        String accessToken = tokenResp.get("access_token").toString();

        Map<String, Object> profile = HttpClientUtil.getWithAuth("https://kapi.kakao.com/v2/user/me", accessToken);
        if (profile == null || !profile.containsKey("id")) throw new RuntimeException("kakao profile error");

        String providerId = profile.get("id").toString();
        // 카카오 이메일은 비즈니스 앱 승인이 필요하므로 여기서는 이메일을 사용하지 않습니다.
        String email = "";
        Map<String, Object> kakaoAccount = (Map<String, Object>) profile.getOrDefault("kakao_account", Map.of());
        Map<String, Object> profileObj = (Map<String, Object>) kakaoAccount.getOrDefault("profile", Map.of());
        String nickname = profileObj.getOrDefault("nickname", "").toString();

        return processSocialLogin("kakao", providerId, email, nickname);
    }

    private String processSocialLogin(String provider, String providerId, String email, String nickname) {
        // 1. provider+providerId 조회
        User user = userDAO.findByProviderAndProviderId(provider, providerId);
        if (user == null) {
            // 2. 이메일이 이미 존재하는지 확인
            User existingByEmail = null;
            if (email != null && !email.isEmpty()) existingByEmail = userDAO.findByEmail(email);
            if (existingByEmail != null) {
                // 충돌: 같은 이메일이 로컬 계정으로 존재하면 현재 단순히 에러를 던짐. 개선 필요.
                throw new RuntimeException("email already exists");
            }
            // 3. 신규 사용자 생성
            userDAO.insertSocialUser(email, nickname == null || nickname.isEmpty() ? "social_user" : nickname, provider, providerId);
            user = userDAO.findByProviderAndProviderId(provider, providerId);
        }
        // 4. JWT 발급
        return jwtConfig.createToken(user.getId());
    }
}
