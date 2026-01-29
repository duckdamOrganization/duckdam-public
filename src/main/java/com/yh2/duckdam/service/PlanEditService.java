package com.yh2.duckdam.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yh2.duckdam.dao.ConversationDao;
import com.yh2.duckdam.dao.MessageDao;
import com.yh2.duckdam.domain.AiType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanEditService {

    private final ConversationDao conversationDao;
    private final MessageDao messageDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PlanEditService(
            ConversationDao conversationDao,
            MessageDao messageDao
    ) {
        this.conversationDao = conversationDao;
        this.messageDao = messageDao;
    }

    /**
     * ✅ 계획 수정 시작
     * - CONFIRMATION 상태에서만 가능
     * - 상태를 QUESTION으로 이동
     * - 최신 PLAN_CREATION 요약을 QUESTION으로 출력
     */
    @Transactional
    public void startEdit(Long userId, Long conversationId) {

        // 1) 소유자 검증
        if (!conversationDao.isOwner(conversationId, userId)) {
            throw new IllegalStateException("대화 소유자가 아님");
        }

        // 2) CONFIRMATION → QUESTION 전환 (원자적)
        // - updated == 0 이면 CONFIRMATION 상태가 아님
        int updated = conversationDao.moveToQuestionIfConfirmation(conversationId, userId);
        if (updated == 0) {
            throw new IllegalStateException("CONFIRMATION 상태에서만 수정 시작 가능");
        }

        // 3) 최신 PLAN_CREATION payload 조회
        String payload = messageDao.findLatestPlanCreationPayload(conversationId);
        if (payload == null) {
            throw new IllegalStateException("PLAN_CREATION payload 없음");
        }

        // 4) 계획 요약 생성
        String summary = buildPlanSummary(payload);

        // 5) QUESTION 메시지 생성
        String questionText =
                "꽥! 현재 계획은 아래와 같아.\n\n" +
                        summary +
                        "\n\n어디를 바꿀지 말해봐. (예: 시간 / 기간 / 빈도 / 강도 / 단계 추가·삭제)";

        String questionPayload;
        try {
            questionPayload = """
            {
              "schema_version": 1,
              "content": {
                "text": %s
              }
            }
            """.formatted(objectMapper.writeValueAsString(questionText));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("question payload 생성 실패", e);
        }

        // 6) assistant QUESTION 메시지 저장
        messageDao.insertMessage(
                conversationId,
                "assistant",
                AiType.QUESTION.name(),
                questionPayload
        );
    }

    /**
     * ✅ PLAN_CREATION payload → 사람이 읽을 요약 텍스트
     */
    private String buildPlanSummary(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode data = root.at("/content/data");

            String title = data.path("goal_title").asText("");
            int horizonDays = data.path("horizon_days").asInt(0);

            JsonNode steps = data.path("steps");
            StringBuilder sb = new StringBuilder();

            if (!title.isBlank()) {
                sb.append("- 목표: ").append(title).append("\n");
            }
            if (horizonDays > 0) {
                sb.append("- 기간: ").append(horizonDays).append("일\n");
            }

            if (!steps.isArray() || steps.isEmpty()) {
                sb.append("- 단계: (없음)\n");
                return sb.toString().trim();
            }

            sb.append("- 단계:\n");
            for (JsonNode s : steps) {
                int order = s.path("order").asInt(0);
                String time = s.path("scheduled_time").asText("");
                String stepTitle = s.path("step_title").asText("");
                String freq = s.path("frequency").asText("");

                sb.append(order > 0 ? "  " + order + ") " : "  - ")
                        .append(time.isBlank() ? "" : time + " ")
                        .append(stepTitle)
                        .append(freq.isBlank() ? "" : " [" + freq + "]")
                        .append("\n");
            }

            return sb.toString().trim();

        } catch (Exception e) {
            return "(현재 계획 요약을 불러오지 못했어요)";
        }
    }
}
