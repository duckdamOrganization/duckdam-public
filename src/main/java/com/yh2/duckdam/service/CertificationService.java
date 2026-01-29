package com.yh2.duckdam.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yh2.duckdam.client.AiMessage;
import com.yh2.duckdam.client.OpenAiClient;
import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.CertificationDAO;
import com.yh2.duckdam.dao.GoalStepsDao;
import com.yh2.duckdam.dao.GoalsDao;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.GoalStepSuccessPercentResponse;
import com.yh2.duckdam.entity.GoalSteps;
import com.yh2.duckdam.entity.User;
import com.yh2.duckdam.entity.UserProfile;
import com.yh2.duckdam.entity.UserSetting;
import com.yh2.duckdam.util.UniqueFileNameGenerator;
import io.jsonwebtoken.Claims;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
public class CertificationService {

    JwtConfig jwtConfig;
    UserDAO userDAO;
    S3Client s3Client;
    CertificationDAO certificationDAO;
    GoalStepsDao goalStepsDao;
    GoalsDao goalsDao;
    OpenAiClient openAiClient;
    GoalStepPredictionService predictionService; // ✅ 추가
    private static final Logger log = LoggerFactory.getLogger(CertificationService.class);

    @Value("${cloud.aws.s3.bucket}")
    String bucket;

    public CertificationService(
            JwtConfig jwtConfig,
            UserDAO userDAO,
            S3Client s3Client,
            CertificationDAO certificationDAO,
            GoalStepsDao goalStepsDao,
            OpenAiClient openAiClient,
            GoalsDao goalsDao,
            GoalStepPredictionService predictionService  // ✅ 추가
    ) {
        this.jwtConfig = jwtConfig;
        this.userDAO = userDAO;
        this.s3Client = s3Client;
        this.certificationDAO = certificationDAO;
        this.goalStepsDao = goalStepsDao;
        this.openAiClient = openAiClient;
        this.goalsDao = goalsDao;
        this.predictionService = predictionService;  // ✅ 추가
    }

    public void certifySchedule(
            String token,
            String tag,
            String content,
            MultipartFile image,
            Long goalId,
            Long stepId
    ) {
        Long userId;
        try {
            userId = getUserId(token);
        } catch (Exception e) {
            throw new RuntimeException("NO_USER");
        }

        UserProfile userProfile = userDAO.getUserProfileById(userId);
        GoalSteps goalSteps = goalStepsDao.getGoalStepsById(stepId);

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

        try {
            // ✅ 1. 기본 점수 (LLM이 난이도별로 정한 점수)
            Integer basePoint = goalSteps.getRewardPoint();
            log.info("Base reward point: {}", basePoint);

            // ✅ 2. 성공확률 예측
            int bonusPoint = 0;
            try {
                GoalStepSuccessPercentResponse prediction =
                        predictionService.predictSuccessPercent(stepId, userId)
                                .block(Duration.ofSeconds(10));

                if (prediction != null) {
                    log.info("Success prediction: {}%", prediction.successPercent());

                    // ✅ 3. 33% 미만이면 보너스 +20점
                    if (prediction.successPercent() < 33.0) {
                        bonusPoint = 20;
                        log.info("Low success rate detected! Bonus +{} points", bonusPoint);
                    }
                }
            } catch (Exception e) {
                // 예측 실패 시에도 기본 점수는 지급
                log.error("Failed to predict success rate, proceeding with base points only", e);
            }

            // ✅ 4. 최종 점수 계산 및 지급
            int totalPoint = basePoint + bonusPoint;
            Integer currentPoint = userProfile.getTotalRankPoint();
            userDAO.updateUserPoint(userId, currentPoint + totalPoint);

            log.info("Points awarded - Base: {}, Bonus: {}, Total: {}",
                    basePoint, bonusPoint, totalPoint);

            User user = userDAO.findById(userId);

            String personality = user.getComment();
            if (personality == null || personality.isBlank()) {
                personality = "보통";
            }

            AIComment ai = generateCertificationAiComment(
                    content,
                    personality,
                    goalSteps.getDifficulty()
            );

            // 인증 저장
            if (imgUrl != null) {
                certificationDAO.createReview(
                        userId,
                        content,
                        imgUrl,
                        goalId,
                        stepId,
                        tag,
                        ai.getAiComment(),
                        ai.getDuckType()
                );
            } else {
                certificationDAO.createReview(
                        userId,
                        content,
                        goalId,
                        stepId,
                        tag,
                        ai.getAiComment(),
                        ai.getDuckType()
                );
            }

            // goal_step 완료 처리
            LocalDateTime completedAt = LocalDateTime.now();
            LocalDateTime expiredAt = calculateExpiry(
                    completedAt,
                    goalSteps.getFrequency(),
                    goalSteps.getGracePeriodMinutes()
            );
            goalStepsDao.markCompleted(stepId, completedAt, expiredAt);

        } catch (Exception e) {
            throw new RuntimeException("BAD_REQ", e);
        }
    }

    private Long getUserId(String token) {
        Claims claims = jwtConfig.getTokenClaims(token.substring(7));
        Long userId = Long.parseLong(claims.getSubject());

        if (!userDAO.isMember(userId)) {
            throw new RuntimeException();
        }
        return userId;
    }

    // =========================
    // AI 인증 코멘트 생성
    // =========================

    private AIComment generateCertificationAiComment(
            String content,
            String personality,
            String difficulty
    ) {
        String systemPrompt = certificationSystemPrompt(personality, difficulty);

        List<AiMessage> messages = List.of(
                new AiMessage("system", systemPrompt),
                new AiMessage("user", content)
        );

        try {
            String response = openAiClient.chat(messages).text();
            ObjectMapper mapper = new ObjectMapper();
            AIComment result = mapper.readValue(response, AIComment.class);

            // 안전 보정
            result.duckType = Math.min(4, Math.max(1, result.duckType));

            return result;

        } catch (Exception e) {
            // fallback
            return new AIComment(
                    "오늘도 한 걸음 나아갔어. 완벽하지 않아도 충분해.",
                    1,
                    1
            );
        }
    }

    private String certificationSystemPrompt(String userPersonality, String difficulty) {
        return """
너는 사용자의 일정 인증을 보고
오리 캐릭터가 직접 말해주는 코치다.

❗중요❗
- 반드시 "오리" 말투로 말해야 한다
- 사람처럼 말하면 안 된다
- 문장 중 최소 1번 이상 "꽥" 또는 오리 의성어를 포함하라

반드시 JSON 형식으로만 응답하라.
JSON 외의 텍스트는 절대 출력하지 마라.

[사용자 성향]
- %s

[일정 난이도]
- %s

[aiComment 작성 규칙]
- 한국어
- 2~3문장
- 오리 말투 유지
- 의성어(꽥)는 자연스럽게 문장 중간 또는 끝에 사용
- 모든 문장에 의성어를 넣을 필요는 없음
- 문장 시작을 항상 의성어로 하지 말 것
- 과도한 반복 금지

[duckType 선택 규칙]
1 = 일반적인 오리  
   - 차분하지만 오리 특유의 말투
   - 예: "꽥, 오늘도 잘 해냈다꽥."

2 = 화가난 오리  
   - 투덜대지만 공격적이지 않음
   - 예: "꽥… 이 정도로 만족하면 안 되지 않겠꽥?"

3 = 지적인 오리  
   - 분석적, 논리적
   - 예: "꽥. 이 패턴은 꽤 효율적인 수행 방식이야."

4 = 웃는 오리  
   - 매우 긍정적, 신남
   - 예: "꽥꽥! 이건 완전 성공이잖아!"

[출력 JSON 형식 – 반드시 정확히 지켜라]
{
  "aiComment": "string",
  "duckType": number
}

duckType은 1~4 범위를 절대 벗어나지 마라.
""".formatted(userPersonality, difficulty);
    }

    // =========================
    // 만료 시각 계산
    // =========================

    private LocalDateTime calculateExpiry(
            LocalDateTime completedAt,
            String frequency,
            int gracePeriodMinutes
    ) {
        if (frequency == null) {
            return completedAt.toLocalDate()
                    .plusDays(1)
                    .atStartOfDay()
                    .plusMinutes(gracePeriodMinutes);
        }

        LocalDateTime baseExpiry = switch (frequency) {
            case "DAILY" -> completedAt.toLocalDate().plusDays(1).atStartOfDay();
            case "WEEKLY" -> {
                LocalDate nextMonday = completedAt.toLocalDate()
                        .with(TemporalAdjusters.next(DayOfWeek.MONDAY));
                yield nextMonday.atStartOfDay();
            }
            default -> completedAt.toLocalDate().plusDays(1).atStartOfDay();
        };

        return baseExpiry.plusMinutes(gracePeriodMinutes);
    }

    // =========================
    // AI 결과 DTO
    // =========================

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    private static class AIComment {
        private String aiComment;
        private Integer duckType;
        private Integer stempType;
    }
}
