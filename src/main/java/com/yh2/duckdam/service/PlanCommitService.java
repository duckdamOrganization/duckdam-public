// 파일: com.yh2.duckdam.service.PlanCommitService
package com.yh2.duckdam.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yh2.duckdam.dao.ConversationDao;
import com.yh2.duckdam.dao.GoalStepsDao;
import com.yh2.duckdam.dao.GoalsDao;
import com.yh2.duckdam.dao.MessageDao;
import com.yh2.duckdam.domain.AiType;
import com.yh2.duckdam.domain.GoalCategory;   // ✅ 추가
import com.yh2.duckdam.entity.GoalSteps;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class PlanCommitService {

    private final MessageDao messageDao;
    private final GoalsDao goalsDao;
    private final GoalStepsDao goalStepsDao;
    private final ConversationDao conversationDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PlanCommitService(
            MessageDao messageDao,
            GoalsDao goalsDao,
            GoalStepsDao goalStepsDao,
            ConversationDao conversationDao
    ) {
        this.messageDao = messageDao;
        this.goalsDao = goalsDao;
        this.goalStepsDao = goalStepsDao;
        this.conversationDao = conversationDao;
    }

    @Transactional
    public void commitLatestPlan(Long userId, Long conversationId) {
        try {
            String payload = messageDao.findLatestPlanCreationPayload(conversationId);
            if (payload == null) throw new IllegalStateException("PLAN_CREATION payload 없음");

            JsonNode root = objectMapper.readTree(payload);
            JsonNode data = root.at("/content/data");
            if (data.isMissingNode() || data.isNull()) throw new IllegalStateException("PLAN_CREATION data 없음");

            String goalTitle = data.path("goal_title").asText("새 목표");
            int horizonDays = data.path("horizon_days").asInt(0);

            // ✅ goal_category 읽기 + enum으로 정규화
            GoalCategory goalCategory = GoalCategory.from(data.path("goal_category").asText(null));

            LocalDate startDate = LocalDate.now();
            LocalDate endDate = (horizonDays > 0) ? startDate.plusDays(horizonDays) : null;

            // 1) goals 저장 (category 포함)
            Long goalId = goalsDao.insertGoal(
                    userId,
                    goalTitle,
                    goalCategory.name(), // ✅ "운동" | "다이어트" | ...
                    startDate,
                    endDate,
                    "ACTIVE",
                    conversationId
            );

            // 2) steps 파싱
            JsonNode stepsNode = data.path("steps");
            if (!stepsNode.isArray() || stepsNode.size() == 0) {
                throw new IllegalStateException("PLAN_CREATION steps 없음");
            }

            List<GoalSteps> steps = new ArrayList<>();
            for (JsonNode n : stepsNode) {
                GoalSteps s = new GoalSteps();
                s.setGoalId(goalId);
                s.setStepOrder(n.path("order").asInt());
                s.setStepTitle(n.path("step_title").asText(""));
                s.setStepContent(n.path("step_content").asText(""));
                s.setFrequency(n.path("frequency").asText(null));
                s.setWhenText(n.path("when_text").asText(null));
                s.setScheduledTime(n.path("scheduled_time").asText(null)); // HH:mm

                String difficulty = normalizeDifficulty(n.path("difficulty").asText("NORMAL"));
                s.setDifficulty(difficulty);
                s.setRewardPoint(rewardPointOf(difficulty));

                s.setMetric(n.path("metric").asText(null));
                s.setGracePeriodMinutes(n.path("grace_period_minutes").asInt(0));

                steps.add(s);
            }

            // 3) goal_steps 저장
            goalStepsDao.insertSteps(goalId, steps);

            // 4) conversation 반영
            conversationDao.updateActiveGoalId(conversationId, goalId);
            conversationDao.updateStatus(conversationId, "COMPLETED");
            conversationDao.updateAiType(conversationId, AiType.CHAT.name());

            // ✅ commit 완료 후: 해당 conversation의 메시지 전부 삭제
            messageDao.deleteByConversationId(conversationId);

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String normalizeDifficulty(String raw) {
        if (raw == null) return "NORMAL";
        String t = raw.trim().toUpperCase(Locale.ROOT);

        if (t.contains("EASY")) return "EASY";
        if (t.contains("HARD")) return "HARD";
        if (t.contains("NORMAL")) return "NORMAL";

        // 한글 방어
        if (t.contains("쉬") || t.contains("초급")) return "EASY";
        if (t.contains("어려") || t.contains("고급")) return "HARD";
        if (t.contains("보통") || t.contains("중급")) return "NORMAL";

        return "NORMAL";
    }

    private int rewardPointOf(String difficulty) {
        return switch (difficulty) {
            case "EASY" -> 10;
            case "HARD" -> 30;
            default -> 20;
        };
    }
}
