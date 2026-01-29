package com.yh2.duckdam.service;

import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.BorderDAO;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.*;
import com.yh2.duckdam.entity.*;
import com.yh2.duckdam.util.UniqueFileNameGenerator;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class UserService
{
    PasswordEncoder passwordEncoder;
    UserDAO userDAO;
    JwtConfig jwtConfig;
    BorderDAO borderDAO;
    S3Client s3Client;

    @Value("${cloud.aws.s3.bucket}")
    String bucket;

    public UserService(PasswordEncoder passwordEncoder, UserDAO userDAO, JwtConfig jwtConfig,
                       BorderDAO borderDAO, S3Client s3Client)
    {
        this.passwordEncoder = passwordEncoder;
        this.userDAO = userDAO;
        this.jwtConfig = jwtConfig;
        this.borderDAO = borderDAO;
        this.s3Client = s3Client;
    }

    public void signup(UserRequest userRequest)
    {
        String password = passwordEncoder.encode(userRequest.getPassword());
        userRequest.setPassword(password);

        // 👈 type 리스트를 문자열로 가공
        String typeString = userRequest.getType() != null && !userRequest.getType().isEmpty()
                ? String.join(",", userRequest.getType())
                : null;

        try
        {
            userDAO.signUp(userRequest, typeString);
            User user = userDAO.findByEmail(userRequest.getEmail());
            borderDAO.insertUserBorder(user.getId());
            userDAO.insertUserProfile(user.getId());
            userDAO.insertUserSettings(user.getId());
        }
        catch (Exception e)
        {
            throw new RuntimeException("중복된 이메일");
        }
    }


    public void signupgoogle(@Valid GoogleRequest googleRequest, String token)
    {
        Long userId;

        try
        {
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        // 👈 type 리스트를 문자열로 가공
        String typeString = googleRequest.getType() != null && !googleRequest.getType().isEmpty()
                ? String.join(",", googleRequest.getType())
                : null;

        try
        {
            userDAO.updateGoogleUser(userId, googleRequest, typeString);
            borderDAO.insertUserBorder(userId);
            userDAO.insertUserProfile(userId);
            userDAO.insertUserSettings(userId);
        }
        catch (Exception e)
        {
            throw new RuntimeException("Bad Request");
        }
    }

    public LoginResponse login(UserRequest userRequest)
    {
        if (userRequest.getEmail() == null || userRequest.getEmail().isEmpty())
        {
            throw new RuntimeException();
        }

        if (userRequest.getPassword() == null || userRequest.getPassword().isEmpty())
        {
            throw new RuntimeException();
        }
        // 1. 데이터베이스에서 입력값에 해당하는 정보를 가져온다.
        User user = userDAO.login(userRequest);
        // 2. 유저가 있는지 확인한 후, 없다면 회원가입을 권유한다.
        if(user == null)
        {
            throw new RuntimeException("회원가입 필요");
        }
        // 3. 유저정보가 있다면 비밀번호를 확인한다.
        if (!passwordEncoder.matches(userRequest.getPassword(), user.getPassword()))
        {
            throw new RuntimeException("비밀번호 다름");
        }
        // 4. 유저 세팅을 가져온다.
        UserSetting userSetting = userDAO.getUserSettingsById(user.getId());
        // 5. JWT 토큰을 발급한다.
        String token = jwtConfig.createToken(user.getId());
        // 6. 유저 보더 정보를 가져온다.
        UserProfile profile = userDAO.getUserEquippedBorder(user.getId());
        // 7. 응답을 반환한다.
        LoginResponse response = new LoginResponse(token, "안녕하세요!", user.getIsJoinRank(), userSetting.getIsPushOn(), profile.getEquippedBorderId());
        return response;
    }


    public UserSettingProfileResponse getUserSettingProfile(String token)
    {
        Long userId;

        try
        {
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        UserSettingProfile profile = userDAO.getUserSettingProfile(userId);
        // 👈 DB 문자열 → 리스트 변환
        if (profile.getType() != null && !profile.getType().isEmpty()) {
            profile.setTypeList(Arrays.asList(profile.getType().split(",")));
        } else {
            profile.setTypeList(new ArrayList<>());
        }
        List<UserBorder> border = userDAO.getUserBorder(userId);

        UserSettingProfileResponse response = new UserSettingProfileResponse(profile, border);
        return response;
    }


    public AISettingResponse getAISetting(String token)
    {
        Long userId;

        try
        {
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        AISetting aiSetting = userDAO.getAISetting(userId);
        AISettingResponse response = new AISettingResponse(aiSetting);
        return response;
    }

    // 이메일 중복 체크
    public boolean isEmailTaken(String email) {
        return userDAO.isEmailTaken(email);
    }

    // 닉네임 중복 체크
    public boolean isNicknameTaken(String nickname) {
        return userDAO.isNicknameTaken(nickname);
    }

    // OAuth2 (Google/Kakao)로 로그인한 사용자를 찾거나 새로 생성하여 반환합니다.
    public User findOrCreateOAuthUser(String provider, OAuth2User oAuth2User) {
        Map<String, Object> attrs = oAuth2User.getAttributes();

        String providerId = "";
        String email = "";
        String nickname = "social_user";

        if ("GOOGLE".equalsIgnoreCase(provider)) {
            // Google: sub, email, name
            Object sub = attrs.get("sub");
            if (sub != null) providerId = sub.toString();
            Object em = attrs.get("email");
            if (em != null) email = em.toString();
            Object name = attrs.get("name");
            if (name != null) nickname = name.toString();
        } else if ("KAKAO".equalsIgnoreCase(provider)) {
            // Kakao: id, kakao_account.email, kakao_account.profile.nickname
            Object id = attrs.get("id");
            if (id != null) providerId = id.toString();
            Object kakaoAccount = attrs.get("kakao_account");
            if (kakaoAccount instanceof Map) {
                Map<?,?> acc = (Map<?,?>) kakaoAccount;
                Object em = acc.get("email");
                if (em != null) email = em.toString();
                Object profile = acc.get("profile");
                if (profile instanceof Map) {
                    Object nick = ((Map<?,?>) profile).get("nickname");
                    if (nick != null) nickname = nick.toString();
                }
            }
        } else {
            // 기타 프로바이더: 일반 필드 시도
            Object id = attrs.get("id");
            if (id != null) providerId = id.toString();
            Object em = attrs.get("email");
            if (em != null) email = em.toString();
            Object name = attrs.get("name");
            if (name != null) nickname = name.toString();
        }

        // DB에서 provider + providerId로 사용자 조회
        User user = userDAO.findByProviderAndProviderId(provider, providerId);
        if (user != null) return user;

        // 이메일이 이미 존재하면 충돌 처리(현재는 에러 발생)
        if (email != null && !email.isEmpty()) {
            User existing = userDAO.findByEmail(email);
            if (existing != null) {
                throw new RuntimeException("이미 동일한 이메일로 가입된 계정이 있습니다.");
            }
        }

        // 신규 사용자 생성
        userDAO.insertSocialUser(email, nickname, provider, providerId);
        user = userDAO.findByProviderAndProviderId(provider, providerId);
        return user;
    }

    public void updateUser(String token, Long age, String nickname, String comment,
                           List<String> type, MultipartFile image, Long borderId)
    {
        Long userId;

        try
        {
            userId = getUserId(token);
        }
        catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        // 👈 type 리스트를 문자열로 가공
        String typeString = type != null && !type.isEmpty()
                ? String.join(",", type)
                : null;

        String imgUrl = null;

        // 사진 업로드
        if (image != null && !image.isEmpty()) {
            String fileName = UniqueFileNameGenerator.generateUniqueFileNameId(userId, "jpg");

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(fileName)
                    .contentLength(image.getSize())
                    .contentType(image.getContentType())
                    .acl(ObjectCannedACL.PUBLIC_READ)
                    .build();

            try {
                s3Client.putObject(
                        putObjectRequest,
                        RequestBody.fromInputStream(image.getInputStream(), image.getSize())
                );
            } catch (IOException e) {
                throw new RuntimeException("S3_FAIL");
            }

            imgUrl = "https://" + bucket + ".s3.amazonaws.com/" + fileName;
        }

        int updated = userDAO.updateUser(userId, age, nickname, comment, typeString);
        int updatedProfile = userDAO.updateUserImage(userId, imgUrl, borderId);
        if (updated == 0 && updatedProfile == 0)
        {
            throw new RuntimeException("UPDATE_FAILED");
        }
    }

    public void updateAISetting(String token, AISettingRequest userSettingRequest)
    {
        Long userId;

        try
        {
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        int updated = userDAO.updateAISetting(userId, userSettingRequest);
        if (updated == 0) {
            throw new RuntimeException("UPDATE_FAILED");
        }
    }

    private Long getUserId(String token)
    {
        // Bearer 부분을 substring 으로 제거하고 토큰을 넣어준다.
        Claims claims = jwtConfig.getTokenClaims(token.substring(7));
        // 유저 아이디를 뽑아낸다.
        String strUserId = claims.getSubject();
        // 문자열 유저 아이디를 Long으로 변환한다.
        Long userId = Long.parseLong(strUserId);
        // DB에 있는 유저가 맞는지 확인한다.
        if (!userDAO.isMember(userId))
        {
            throw new RuntimeException();
        }

        return userId;
    }
}
