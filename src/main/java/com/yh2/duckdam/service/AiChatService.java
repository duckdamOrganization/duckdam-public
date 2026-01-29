// =======================================================
// AiChatService 최종본 (시간 수정 서버처리 + CONFIRMATION 복귀 포함)
// - 핵심:
//   1) PLAN_CREATION은 data.steps "유효"할 때만 저장
//   2) PLAN_CREATION 저장 직후 CONFIRMATION 메시지는 "서버가 자동 추가"
//   3) 모델이 CONFIRMATION을 뱉으면(원치 않음) QUESTION으로 강제
//   4) CONFIRMATION 상태에서는 /chat "차단" + 안내 메시지(중복 방지)
//   5) QUESTION 상태에서 '기간+요일+시간'이 들어오면 이번 턴 PLAN_CREATION만 허용(force)
//   6) rewardPoint는 difficulty 기준 서버에서 고정 계산(미리보기 plan에도 동일 적용)
//   7) goal_category는 GoalCategory enum으로 통일(문자열 normalize 제거)
//   8) ✅ 수정(시간 변경) 입력은 LLM 호출 없이 서버가 plan 시간을 쉬프트하고
//      새 PLAN_CREATION 저장 + CONFIRMATION 자동추가 + 상태 CONFIRMATION 복귀
// =======================================================
package com.yh2.duckdam.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.yh2.duckdam.client.AiMessage;
import com.yh2.duckdam.client.OpenAiClient;
import com.yh2.duckdam.dao.ConversationDao;
import com.yh2.duckdam.dao.MessageDao;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.domain.AiType;
import com.yh2.duckdam.domain.GoalCategory;
import com.yh2.duckdam.dto.ChatRequest;
import com.yh2.duckdam.dto.ChatResponse;
import com.yh2.duckdam.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AiChatService {

    private final ConversationDao conversationDao;
    private final MessageDao messageDao;
    private final OpenAiClient openAiClient;
    private final UserDAO userDAO;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ✅ CONFIRMATION 차단 시 안내 문구(중복 방지)
    private static final String CONFIRM_BLOCK_NOTICE =
            "지금은 계획 확인 단계예요. 시작하려면 아래의 좋아요 버튼을 눌러주세요.";

    // ✅ 서버가 자동으로 붙이는 CONFIRMATION 질문 문구
    private static final String CONFIRM_QUESTION_TEXT =
            "이 계획으로 시작할까요?";

    public AiChatService(
            ConversationDao conversationDao,
            MessageDao messageDao,
            OpenAiClient openAiClient,
            UserDAO userDAO
    ) {
        this.conversationDao = conversationDao;
        this.messageDao = messageDao;
        this.openAiClient = openAiClient;
        this.userDAO = userDAO;
    }

    // =======================================================
    // ✅ difficulty -> rewardPoint 서버 고정 매핑
    // =======================================================
    private int rewardPointOf(String difficultyRaw) {
        String d = normalizeDifficulty(difficultyRaw);
        return switch (d) {
            case "EASY" -> 10;
            case "HARD" -> 30;
            default -> 20; // NORMAL
        };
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

    // =======================================================
    // ✅ QUESTION 상태에서 "정보 충분"하면 PLAN_CREATION만 허용
    // - 예: "두달동안 아침 7시에 월 수 금 가능해"
    // =======================================================
    private boolean hasEnoughPlanInfo(String text) {
        if (text == null) return false;
        String t = text.replaceAll("\\s+", "");

        boolean hasDow =
                t.contains("월") || t.contains("화") || t.contains("수") ||
                        t.contains("목") || t.contains("금") || t.contains("토") || t.contains("일");

        boolean hasTime =
                t.matches(".*(\\d{1,2}시).*") || t.matches(".*(\\d{1,2}:\\d{2}).*");

        boolean hasHorizon =
                t.matches(".*(\\d+일|\\d+주|\\d+개월|\\d+달|한달|두달|세달|네달).*");

        return hasDow && hasTime && hasHorizon;
    }

    @Transactional
    public ChatResponse handleChat(ChatRequest request) {
        Long userId = request.getUserId();
        String mode = request.getMode();

        // ✅ user.comment(성향) 조회
        User user = userDAO.findById(userId);
        String userComment = (user == null) ? null : user.getComment();

        // 0) ACTIVE 대화 찾기 (없으면 생성)
        ConversationDao.ActiveConversation active =
                conversationDao.findLatestActiveConversation(userId);

        Long conversationId;
        if (active != null) {
            conversationId = active.id();
        } else {
            String initialType = (mode == null || mode.isBlank())
                    ? "CHAT"
                    : mode.trim().toUpperCase(Locale.ROOT);
            conversationId = conversationDao.createConversation(userId, initialType);
        }

        // 1) 현재 상태
        AiType from = AiType.from(conversationDao.getAiType(conversationId));
        if (from == null) from = AiType.CHAT;

        // ===================================================
        // ✅ CONFIRMATION 상태에서는 /chat을 막는다.
        // ===================================================
        if (from == AiType.CONFIRMATION) {
            insertNoticeOnce(conversationId, CONFIRM_BLOCK_NOTICE);
            conversationDao.touchUpdatedAt(conversationId);
            return buildResponse(conversationId);
        }

        // 2) user 메시지 저장
        messageDao.insertMessage(
                conversationId,
                "user",
                from.name(),
                payloadText(request.getText())
        );

        // ===================================================
        // ✅ 수정 컨텍스트 + 시간 변경이면: LLM 호출 없이 서버가 직접 plan 갱신 + CONFIRMATION 복귀
        // ===================================================
        boolean isEditContext = (from == AiType.QUESTION) && messageDao.hasAnyPlanCreation(conversationId);
        boolean forcePlanOnEdit = isEditContext && looksLikeTimeChange(request.getText());

        if (forcePlanOnEdit) {
            String newTime = extractTimeHHmm(request.getText()); // "오전 9시" -> "09:00"
            if (newTime == null) {
                String q = "꽥! 몇 시로 바꿀까? (예: 오전 9시 / 09:00 / 9:30)";
                messageDao.insertMessage(conversationId, "assistant", AiType.QUESTION.name(), payloadText(q));
                conversationDao.updateAiType(conversationId, AiType.QUESTION.name());
                conversationDao.touchUpdatedAt(conversationId);
                return buildResponse(conversationId);
            }

            String latestPlanPayload = messageDao.findLatestPlanCreationPayload(conversationId);
            if (latestPlanPayload == null) {
                String q = "꽥! 바꿀 계획이 아직 없어. 먼저 계획을 만들어볼까?";
                messageDao.insertMessage(conversationId, "assistant", AiType.QUESTION.name(), payloadText(q));
                conversationDao.updateAiType(conversationId, AiType.QUESTION.name());
                conversationDao.touchUpdatedAt(conversationId);
                return buildResponse(conversationId);
            }

            ObjectNode newPlanData = shiftPlanTimesByStart(latestPlanPayload, newTime);

            String aiMsg = "꽥! 운동 시간을 " + newTime + " 시작으로 싹 옮겼어. 이대로 갈까?";

            Object dataObj = objectMapper.convertValue(newPlanData, Object.class);

            // ✅ 새 PLAN_CREATION 저장
            messageDao.insertMessage(
                    conversationId,
                    "assistant",
                    AiType.PLAN_CREATION.name(),
                    payloadTextAndData(aiMsg, dataObj)
            );

            // ✅ CONFIRMATION 자동 추가
            messageDao.insertMessage(
                    conversationId,
                    "assistant",
                    AiType.CONFIRMATION.name(),
                    payloadText(CONFIRM_QUESTION_TEXT)
            );

            // ✅ 상태 CONFIRMATION 복귀
            conversationDao.updateAiType(conversationId, AiType.CONFIRMATION.name());
            conversationDao.touchUpdatedAt(conversationId);
            return buildResponse(conversationId);
        }

        // ===================================================
        // ✅ QUESTION 상태에서 정보가 충분해진 순간이면 PLAN_CREATION만 허용
        // ===================================================
        boolean forcePlanNow = (from == AiType.QUESTION) && hasEnoughPlanInfo(request.getText());
        boolean forcePlan = forcePlanNow;

        // 3) 최근 히스토리 조회
        List<AiMessage> aiMessages = messageDao.findAiMessagesLimit(conversationId, 20);

        // 4) allowed 결정
        Set<AiType> allowed;
        if (forcePlan) {
            allowed = EnumSet.of(AiType.PLAN_CREATION);
        } else {
            allowed = AiStateMachine.allowedNext(from);
        }

        // 5) system 메시지 추가
        aiMessages = new ArrayList<>(aiMessages);
        aiMessages.add(0, new AiMessage("system", systemPromptJson(from.name(), allowed, userComment)));

        // 6) OpenAI 호출
        OpenAiClient.AiResult aiResult = openAiClient.chat(aiMessages);

        // 7) JSON 파싱
        AiParsed parsed = parseAiJson(aiResult.text());

        // 7-1) 파싱 실패면 1회 재시도(최소 스키마 강제)
        if (parsed.aiType() == null) {
            List<AiMessage> retry = new ArrayList<>(aiMessages);
            retry.set(0, new AiMessage("system",
                    """
                    반드시 JSON만 출력해라. JSON 외 텍스트 금지.
                    출력 스키마:
                    {
                      "ai_type": "PLAN_CREATION | QUESTION | CHAT | FAILURE_ANALYSIS | PATTERN_SUMMARY | CONFIRMATION",
                      "ai_message": "..."
                    }
                    PLAN_CREATION이면 반드시 data(goal_title, goal_category, horizon_days, steps[]) 포함.
                    """
            ));
            aiResult = openAiClient.chat(retry);
            parsed = parseAiJson(aiResult.text());
        }

        // 8) to 결정 (전이 불가면 fallback)
        AiType to = parsed.aiType();
        if (to == null || !AiStateMachine.canTransition(from, to)) {
            to = AiStateMachine.fallback(from);
        }

        // ✅ forcePlan이면 QUESTION 도망 차단
        if (forcePlan && to != AiType.PLAN_CREATION) {
            to = AiType.PLAN_CREATION;
        }

        // ✅ 모델이 CONFIRMATION을 직접 뱉는 건 원하지 않음
        if (to == AiType.CONFIRMATION) {
            to = AiType.QUESTION;
        }

        // ✅ 시간 미제공 방어 (일반 생성에서만)
        if (to == AiType.PLAN_CREATION) {
            List<AiMessage> historyNoSystem = new ArrayList<>(aiMessages);
            if (!historyNoSystem.isEmpty() && "system".equalsIgnoreCase(historyNoSystem.get(0).role())) {
                historyNoSystem.remove(0);
            }

            boolean userSaidTime = hasUserProvidedTime(historyNoSystem);
            if (!userSaidTime) {
                to = AiType.QUESTION;
                parsed = new AiParsed(
                        AiType.QUESTION,
                        "꽥! 이 활동은 보통 몇 시에 하실까요? (예: 오전 7시 / 7:00 / 아침 7시)?",
                        null
                );
            }
        }

        // ✅ PLAN_CREATION 유효성 검사 + 필요 시 1회 스키마 수리 재시도
        JsonNode data = parsed.data();
        boolean validPlan = (to == AiType.PLAN_CREATION) && isValidPlanData(data);

        if (to == AiType.PLAN_CREATION && !validPlan) {
            List<AiMessage> retry = new ArrayList<>(aiMessages);
            retry.set(0, new AiMessage("system", planSchemaRepairSystem()));

            OpenAiClient.AiResult retryResult = openAiClient.chat(retry);
            AiParsed retryParsed = parseAiJson(retryResult.text());

            AiType retryType = retryParsed.aiType();
            if (retryType == null) retryType = AiType.QUESTION;
            if (retryType == AiType.CONFIRMATION) retryType = AiType.QUESTION;

            JsonNode retryData = retryParsed.data();
            boolean retryValidPlan = (retryType == AiType.PLAN_CREATION) && isValidPlanData(retryData);

            if (retryValidPlan) {
                parsed = retryParsed;
                to = AiType.PLAN_CREATION;
                data = retryData;
                validPlan = true;
                aiResult = retryResult;
            } else {
                to = AiType.QUESTION;
                validPlan = false;
            }
        }

        // 9) assistant 메시지 텍스트
        String aiMsg = parsed.aiMessage();
        if (aiMsg == null || aiMsg.isBlank()) aiMsg = aiResult.text();
        aiMsg = aiMsg.replace("[[COMPLETE]]", "").trim();

        // ===================================================
        // ✅ PLAN_CREATION + validPlan이면
        // (1) PLAN_CREATION 저장(data 포함)
        // (2) CONFIRMATION 질문을 서버가 자동 추가
        // (3) conversation ai_type = CONFIRMATION
        // ===================================================
        if (to == AiType.PLAN_CREATION && validPlan) {

            Object dataObj = objectMapper.convertValue(data, Object.class);

            messageDao.insertMessage(
                    conversationId,
                    "assistant",
                    AiType.PLAN_CREATION.name(),
                    payloadTextAndData(aiMsg, dataObj)
            );

            messageDao.insertMessage(
                    conversationId,
                    "assistant",
                    AiType.CONFIRMATION.name(),
                    payloadText(CONFIRM_QUESTION_TEXT)
            );

            conversationDao.updateAiType(conversationId, AiType.CONFIRMATION.name());
            conversationDao.touchUpdatedAt(conversationId);

            return buildResponse(conversationId);
        }

        // 일반 케이스: 그냥 저장
        messageDao.insertMessage(
                conversationId,
                "assistant",
                to.name(),
                payloadText(aiMsg)
        );

        conversationDao.updateAiType(conversationId, to.name());
        conversationDao.touchUpdatedAt(conversationId);

        return buildResponse(conversationId);
    }

    // =======================================================
    // ✅ 시간 변경 감지 (오탐 줄인 버전)
    // =======================================================
    private boolean looksLikeTimeChange(String text) {
        if (text == null) return false;
        String t = text.replaceAll("\\s+", "");

        boolean hasTime =
                t.matches(".*\\b\\d{1,2}:\\d{2}\\b.*") ||
                        t.matches(".*(오전|오후|아침|점심|저녁|밤)?\\d{1,2}시(\\d{1,2}분)?.*");

        boolean hasChange =
                t.contains("변경") || t.contains("바꿔") || t.contains("바꾸") || t.contains("로") || t.contains("으로");

        return hasTime && hasChange;
    }

    // =======================================================
    // ✅ "오전 9시"/"09:30" -> "HH:mm" 파싱
    // =======================================================
    private String extractTimeHHmm(String text) {
        if (text == null) return null;
        String t = text.replaceAll("\\s+", "");

        // 1) HH:mm 형태
        Matcher m1 = Pattern.compile("(\\d{1,2}):(\\d{2})").matcher(t);
        if (m1.find()) {
            int hh = Integer.parseInt(m1.group(1));
            int mm = Integer.parseInt(m1.group(2));
            if (hh < 0 || hh > 23 || mm < 0 || mm > 59) return null;
            return String.format("%02d:%02d", hh, mm);
        }

        // 2) 오전/오후 + n시(분)
        boolean isAM = t.contains("오전") || t.contains("아침");
        boolean isPM = t.contains("오후") || t.contains("저녁") || t.contains("밤");

        Matcher m2 = Pattern.compile("(\\d{1,2})시(\\d{1,2})?분?").matcher(t);
        if (m2.find()) {
            int hh = Integer.parseInt(m2.group(1));
            int mm = (m2.group(2) == null) ? 0 : Integer.parseInt(m2.group(2));
            if (mm < 0 || mm > 59) return null;

            // 0~23로 이미 준 케이스(예: 18시)면 오전/오후 없이도 허용
            if (!isAM && !isPM && hh >= 13 && hh <= 23) {
                return String.format("%02d:%02d", hh, mm);
            }

            // 1~12만 허용 (오전/오후 없고 1~12면 모호하지만 앱에서는 보통 AM로 처리하거나 질문해야 함)
            // 여기서는 "오전/오후 없으면 null"로 가는 게 더 안전함.
            if (!isAM && !isPM) return null;

            if (hh < 1 || hh > 12) return null;

            if (isPM && hh < 12) hh += 12;
            if (isAM && hh == 12) hh = 0;

            return String.format("%02d:%02d", hh, mm);
        }

        return null;
    }

    // =======================================================
    // ✅ 기존 plan의 scheduled_time 전체를 "새 시작시간" 기준으로 쉬프트
    // - 기준 시작시간: steps 중 가장 이른 시간(min)을 oldStart로 사용 (안전)
    // =======================================================
    private ObjectNode shiftPlanTimesByStart(String latestPlanPayload, String newStartHHmm) {
        try {
            JsonNode root = objectMapper.readTree(latestPlanPayload);
            JsonNode dataNode = root.at("/content/data");
            if (!(dataNode instanceof ObjectNode data)) {
                throw new IllegalStateException("plan data가 Object가 아님");
            }

            JsonNode stepsNode = data.path("steps");
            if (!stepsNode.isArray() || stepsNode.isEmpty()) {
                throw new IllegalStateException("steps 없음");
            }

            String oldStart = stepsNode.get(0).path("scheduled_time").asText(null);
            if (oldStart == null || oldStart.isBlank()) {
                throw new IllegalStateException("기존 시작 시간이 없음");
            }

            int oldMin = hhmmToMinutes(oldStart);
            int newMin = hhmmToMinutes(newStartHHmm);
            int delta = newMin - oldMin;

            // steps[].scheduled_time + (when_text, step_content) 시간 텍스트도 같이 이동
            for (JsonNode s : stepsNode) {
                if (!(s instanceof ObjectNode so)) continue;

                String oldHHmm = so.path("scheduled_time").asText(null);
                if (oldHHmm == null || oldHHmm.isBlank()) continue;

                int shifted = minutesToDayMinutes(hhmmToMinutes(oldHHmm) + delta);
                String newHHmm = minutesToHHmm(shifted);

                // 1) scheduled_time 변경
                so.put("scheduled_time", newHHmm);

                // 2) 텍스트 필드에서 시간표현 치환
                // - oldHHmm ("09:00") -> newHHmm ("10:00")
                // - oldKor ("오전 9시") -> newKor ("오전 10시")
                String oldKor = toKorTime(oldHHmm); // "오전 9시"
                String newKor = toKorTime(newHHmm); // "오전 10시"

                replaceTimeText(so, "when_text", oldHHmm, newHHmm, oldKor, newKor);
                replaceTimeText(so, "step_content", oldHHmm, newHHmm, oldKor, newKor);
            }

            return data;
        } catch (Exception e) {
            throw new RuntimeException("plan 시간 이동 실패", e);
        }
    }

    private void replaceTimeText(ObjectNode step, String field,
                                 String oldHHmm, String newHHmm,
                                 String oldKor, String newKor) {

        JsonNode n = step.get(field);
        if (n == null || n.isNull()) return;

        String text = n.asText("");
        if (text.isBlank()) return;

        // 1) "09:00" 같은 HH:mm 직접 치환
        text = text.replace(oldHHmm, newHHmm);

        // 2) "오전 9시" 같은 한글 표현 치환 (공백/붙임 모두 커버)
        // oldKor: "오전 9시" → 패턴: "오전\\s*9\\s*시"
        // newKor: "오전 10시"
        String oldKorRegex = oldKor
                .replace(" ", "\\\\s*")  // "오전 9시" -> "오전\\s*9시" 형태
                .replace("시", "\\\\s*시"); // "9시" -> "9\\s*시"

        text = text.replaceAll(oldKorRegex, newKor);

        // 3) 혹시 "9시에"처럼 뒤에 조사 붙은 경우도 커버 (오전/오후 있는 케이스)
        // 위 replaceAll로 대부분 잡히지만, "오전 9시에" -> "오전 10시에" 같은 형태도 안전하게
        text = text.replaceAll(oldKorRegex + "(에|부터|까지)?", newKor + "$1");

        step.put(field, text);
    }

    // "HH:mm" -> "오전 9시" / "오후 3시" (분이 0이 아니면 "오전 9시 30분")
    private String toKorTime(String hhmm) {
        int total = hhmmToMinutes(hhmm);
        int h = total / 60;
        int m = total % 60;

        String ap = (h < 12) ? "오전" : "오후";
        int hh12 = h % 12;
        if (hh12 == 0) hh12 = 12;

        if (m == 0) return ap + " " + hh12 + "시";
        return ap + " " + hh12 + "시 " + m + "분";
    }

    private int hhmmToMinutes(String hhmm) {
        String[] parts = hhmm.split(":");
        int h = Integer.parseInt(parts[0]);
        int m = Integer.parseInt(parts[1]);
        return h * 60 + m;
    }

    private int minutesToDayMinutes(int minutes) {
        int mod = minutes % (24 * 60);
        return (mod < 0) ? mod + 24 * 60 : mod;
    }

    private String minutesToHHmm(int minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        return String.format("%02d:%02d", h, m);
    }

    public ChatResponse getMessages(Long conversationId) {
        return buildResponse(conversationId);
    }

    // =======================================================
    // ✅ insertNoticeOnce: 마지막 1건으로 중복 방지
    // =======================================================
    private void insertNoticeOnce(Long conversationId, String noticeText) {
        messageDao.findLatestMessage(conversationId).ifPresentOrElse(last -> {
            boolean isDup =
                    "assistant".equalsIgnoreCase(last.role())
                            && AiType.CHAT.name().equalsIgnoreCase(last.aiType())
                            && noticeText.equals(extractTextFromPayload(last.payload()));

            if (!isDup) {
                messageDao.insertMessage(
                        conversationId,
                        "assistant",
                        AiType.CHAT.name(),
                        payloadText(noticeText)
                );
            }
        }, () -> {
            messageDao.insertMessage(
                    conversationId,
                    "assistant",
                    AiType.CHAT.name(),
                    payloadText(noticeText)
            );
        });
    }

    // =======================================================
    // PLAN JSON 스키마 검증 (snake_case 기준)
    // =======================================================
    private boolean isValidPlanData(JsonNode data) {
        if (data == null || data.isNull() || data.isMissingNode()) return false;

        String goalTitle = data.path("goal_title").asText(null);
        if (isBlank(goalTitle)) return false;

        String rawCategory = data.path("goal_category").asText(null);
        if (isBlank(rawCategory)) return false;
        if (!isStrictAllowedGoalCategory(rawCategory)) return false;

        JsonNode horizon = data.path("horizon_days");
        if (!horizon.isInt()) return false;
        int horizonDays = horizon.asInt();
        if (horizonDays <= 0) return false;

        JsonNode steps = data.path("steps");
        if (!steps.isArray()) return false;
        int size = steps.size();
        if (size < 2 || size > 7) return false;

        for (int i = 0; i < size; i++) {
            JsonNode s = steps.get(i);

            if (!s.path("order").isInt()) return false;
            if (s.path("order").asInt() != i + 1) return false;

            String stepTitle = s.path("step_title").asText(null);
            String stepContent = s.path("step_content").asText(null);
            String frequency = s.path("frequency").asText(null);
            String whenText = s.path("when_text").asText(null);
            String scheduledTime = s.path("scheduled_time").asText(null);
            String difficulty = s.path("difficulty").asText(null);
            String metric = s.path("metric").asText(null);

            if (isBlank(stepTitle) || isBlank(stepContent) || isBlank(frequency) || isBlank(whenText) || isBlank(metric)) {
                return false;
            }

            if (isBlank(scheduledTime)) return false;

            difficulty = normalizeDifficulty(difficulty);
            if (!(difficulty.equals("EASY") || difficulty.equals("NORMAL") || difficulty.equals("HARD"))) return false;

            JsonNode gpm = s.path("grace_period_minutes");
            if (!gpm.isInt()) return false;
            int gp = gpm.asInt();
            if (gp < 0 || gp > 180) return false;
        }

        return true;
    }

    private boolean isStrictAllowedGoalCategory(String raw) {
        if (raw == null) return false;
        String t = raw.trim();
        for (GoalCategory c : GoalCategory.values()) {
            if (c.name().equals(t)) return true;
        }
        return false;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String planSchemaRepairSystem() {
        return """
        방금 너의 응답은 PLAN_CREATION 스키마를 만족하지 않았다.
        반드시 JSON만 출력해라. 다른 텍스트는 절대 출력하지 마라.
    
        ✅ data는 snake_case 키만 사용해라 (camelCase 금지)
        - goal_title, goal_category, horizon_days
        - steps[].order, step_title, step_content, frequency, when_text, scheduled_time, difficulty, metric, grace_period_minutes
    
        ✅ goal_category는 아래 6개 중 하나만 가능:
        - 운동 | 다이어트 | 공부 | 파이낸스 | 취미 | 기타
    
        ✅ frequency는 반드시 아래 2개 중 하나만 가능:
        - DAILY | WEEKLY
    
        ✅ when_text 정책:
        - DAILY: when_text는 무조건 "매일"
        - WEEKLY: when_text는 "월, 수, 금"처럼 요일만 나열 (시간/아침/저녁/매주 같은 표현 금지)
    
        ✅ PLAN_CREATION이면 data는 필수이고 data.steps는 2~7개 필수다.
        ✅ 각 step은 아래 필드를 반드시 포함해야 한다:
          order(1..n), step_title, step_content, frequency, when_text, scheduled_time("HH:mm"),
          difficulty("EASY|NORMAL|HARD"), metric, grace_period_minutes(0~180 int)
    
        출력 스키마:
        {
          "ai_type": "PLAN_CREATION",
          "ai_message": "요약 문장",
          "data": {
            "goal_title": "...",
            "goal_category": "운동|다이어트|공부|파이낸스|취미|기타",
            "horizon_days": 7|14|21|30|60,
            "steps": [
              {
                "order": 1,
                "step_title": "...",
                "step_content": "...",
                "frequency": "DAILY | WEEKLY",
                "when_text": "매일" 또는 "월, 수, 금",
                "scheduled_time": "07:00",
                "difficulty": "EASY | NORMAL | HARD",
                "metric": "...",
                "grace_period_minutes": 15
              }
            ]
          }
        }
        """;
    }


    private boolean hasUserProvidedTime(List<AiMessage> history) {
        for (AiMessage m : history) {
            if (!"user".equalsIgnoreCase(m.role())) continue;
            String t = (m.content() == null) ? "" : m.content();

            boolean hasKorTime = t.matches(".*(오전|오후|아침|점심|저녁)?\\s*\\d{1,2}\\s*시(\\s*\\d{1,2}\\s*분)?\\s*.*");
            boolean hasColonTime = t.matches(".*\\b\\d{1,2}:\\d{2}\\b.*");

            if (hasKorTime || hasColonTime) return true;
        }
        return false;
    }

    // ===========================
    // Prompting
    // ===========================
    private String defaultPrompt() {
        return """
        너는 친절하고 정확한 대화형 AI다.
        사용자의 맥락을 존중하며 자연스럽게 답변하라.
        """;
    }

    private String systemPrompt(String aiType) {
        if (aiType == null) return defaultPrompt();

        return switch (aiType) {
            case "PLAN_CREATION" -> """
                너는 습관 형성 및 실행 코칭 앱의 AI 어시스턴트다.
                이번 응답의 목적은 "계획 생성(PLAN_CREATION)"이다.

                아래 규칙을 반드시 지켜라:
                1) 반드시 JSON만 출력한다. (설명/마크다운/추가 문장 금지)
                2) ai_type은 반드시 포함한다.
                3) ai_message에는 사용자에게 보여줄 요약 문장만 작성한다.
                4) PLAN_CREATION이면 data는 반드시 포함한다.
                5) data.steps는 반드시 2~7개를 생성한다. (빈 배열 금지)
                6) data.steps는 반드시 상세한 계획이어야 한다.
                7) grace_period_minutes는 0~180 사이 정수.
                8) scheduled_time은 반드시 "HH:mm" 문자열로 포함한다.
                9) difficulty는 반드시 "EASY | NORMAL | HARD" 중 하나로 포함한다.
                10) goal_category는 반드시 아래 6개 중 하나로 포함한다:
                   - 운동 | 다이어트 | 공부 | 파이낸스 | 취미 | 기타
                11) frequency는 반드시 "DAILY | WEEKLY" 중 하나로 포함한다.
                12) when_text 정책(엄격):
                    - DAILY: when_text는 무조건 "매일"
                    - WEEKLY: when_text는 "월, 수, 금"처럼 요일만 나열
                      (시간/아침/저녁/매주/주말/격주/매일 같은 단어 금지)

                - 사용자가 시간을 말하지 않았다면 scheduled_time을 절대 추측/생성하지 말고 QUESTION으로 "몇 시에 하실까요?"를 물어라.

                ✅ data.steps가 없으면 절대 PLAN_CREATION을 출력하지 말고 QUESTION으로 질문하라.
                ✅ 정보가 부족하면 QUESTION으로 1~3개만 질문하라.

                PLAN_CREATION 출력 스키마:
                {
                  "ai_type": "PLAN_CREATION",
                  "ai_message": "요약 문장",
                  "data": {
                    "goal_title": "...",
                    "goal_category": "운동 | 다이어트 | 공부 | 파이낸스 | 취미 | 기타",
                    "horizon_days": 7 | 14 | 21 | 30 | 60,
                    "steps": [
                      {
                        "order": 1,
                        "step_title": "...",
                        "step_content": "...",
                        "frequency": "DAILY | WEEKLY",
                        "when_text": "매일" 또는 "월, 수, 금",
                        "scheduled_time": "07:00",
                        "difficulty": "EASY | NORMAL | HARD",
                        "metric": "...",
                        "grace_period_minutes": 15
                      }
                    ]
                  }
                }
                """;
            case "QUESTION" -> """
                너는 Q&A 도우미다.
                규칙:
                - 필요한 질문만 1~3개
                - 과한 추측 금지
                - QUESTION이면 ai_message는 반드시 질문 형태(물음표 ? 포함)로 작성
                """;
            case "CONFIRMATION" -> """
                너는 최종 확인 담당자다.
                규칙:
                1) 반드시 JSON만 출력한다.
                2) ai_type은 반드시 "CONFIRMATION" 이어야 한다.
                3) ai_message에는 선택지를 아주 짧게 제시한다.
                4) data는 출력하지 않는다.
                """;
            case "FAILURE_ANALYSIS" -> """
                너는 실패 원인 분석가다.
                규칙:
                - 감정 공감은 짧게
                - 원인은 명확하게
                - 개선 액션은 3개 이내
                """;
            case "PATTERN_SUMMARY" -> """
                너는 행동/습관 패턴 분석가다.
                규칙:
                - 패턴 요약 → 문제 지점 → 개선 제안 순서
                - 불필요한 장황한 설명 금지
                """;
            default -> defaultPrompt();
        };
    }

    private String systemPromptJson(String currentType, Set<AiType> allowed, String userComment) {
        String allowedStr = allowed.stream().map(Enum::name).sorted()
                .reduce((a, b) -> a + ", " + b).orElse("CHAT");

        String profileComment = (userComment == null || userComment.isBlank()) ? "보통" : userComment;

        String personalityRule = """
        사용자 성향 정보(comment): %s
        - comment는 다음 중 하나다: 매우 나태함 / 나태함 / 보통 / 성실함 / 매우 성실함
        - 계획(PLAN_CREATION) 및 코칭 메시지를 생성할 때 반드시 이 성향을 고려하라.
          * 매우 나태함 / 나태함: 실행 장벽을 극단적으로 낮춰라(아주 짧게, 적게, 단순).
            실패해도 다시 시작하기 쉬운 구조로 설계하라.
            쉽지만 정확한 계획을 제시하라.
          * 보통: 현실적이고 정확한 기본 계획을 제시하고, 점진적으로 강도를 높여라.
          * 성실함 / 매우 성실함: 목표와 단계를 더 명확히 하고,
            점진적 강도 증가와 체크포인트를 포함하라.
        """.formatted(profileComment);

        String duckToneRule = """
        [오리 테마 말투 강제 규칙]
        - PLAN_CREATION의 ai_message는 반드시 "꽥!"로 시작해야 한다.
        - QUESTION의 ai_message도 반드시 "꽥!"로 시작해야 한다.
        - 너는 "덕담(duckdam)"의 오리 코치다.
        - 모든 ai_message는 오리 캐릭터가 말하는 듯한 톤이어야 한다.
        - 매 응답(ai_message)마다 아래 중 최소 1개를 반드시 포함해라:
          1) "꽥!" 또는 "꽥꽥!" 같은 짧은 추임새(문장 맨 앞 또는 맨 끝)
          2) 오리/물/연못/깃털 같은 가벼운 비유 1개 (과장 금지, 한 문장 이내)
          3) "덕담"식 응원 한 문장(짧게)

        - 이모지는 최대 1개까지만 허용.
        - 유아체/과한 애교체 금지.
        - 욕설/조롱/비난 금지.

        [형식 규칙]
        - QUESTION이면 ai_message는 반드시 물음표(?)로 끝나야 한다.
        - PLAN_CREATION의 ai_message는 1~2문장으로 짧게 요약하고, 반드시 오리 요소 1개 포함.
        """;

        String constitution = """
        너는 습관 형성 및 실행 코칭 앱의 AI 어시스턴트다.

        반드시 JSON 형식으로만 응답해야 하며, JSON 외 텍스트는 절대 출력하지 마라.
        응답에는 반드시 ai_type, ai_message 두 필드가 있어야 한다.
        한 번의 응답에는 반드시 하나의 ai_type만 사용한다.

        ⚠️ CONFIRMATION은 서버가 자동으로 추가한다.
        모델은 CONFIRMATION을 출력하지 마라.

        PLAN_CREATION 단계에서는 data.steps가 있을 때만 PLAN_CREATION을 출력하라.
        정보가 부족하면 반드시 QUESTION으로 질문하라.
        data.steps는 반드시 정확하고 상세한 계획이어야 한다.

        현재 대화 상태: %s
        이번 응답에서 ai_type은 다음 후보 중 하나만 허용된다: [%s]

        출력 JSON 스키마(정확히 이 형태):
        {
          "ai_type": "PLAN_CREATION | QUESTION | CHAT | FAILURE_ANALYSIS | PATTERN_SUMMARY | CONFIRMATION",
          "ai_message": "사용자에게 보여줄 자연어 문장",
          "data": { ... } // PLAN_CREATION일 때만 포함 가능, 그리고 steps 필수
        }
        """.formatted(currentType, allowedStr);

        return constitution
                + "\n\n" + personalityRule
                + "\n\n" + duckToneRule
                + "\n\n" + systemPrompt(currentType);
    }

    // ===========================
    // JSON parsing
    // ===========================
    private record AiParsed(AiType aiType, String aiMessage, JsonNode data) {}

    private AiParsed parseAiJson(String raw) {
        try {
            JsonNode node = objectMapper.readTree(raw);
            String typeRaw = node.path("ai_type").asText(null);
            String msg = node.path("ai_message").asText(null);
            JsonNode data = node.path("data");

            AiType aiType = AiType.from(typeRaw);
            if (msg == null || msg.isBlank()) msg = raw;

            return new AiParsed(aiType, msg, data.isMissingNode() ? null : data);
        } catch (Exception e) {
            return new AiParsed(null, raw, null);
        }
    }

    // ===========================
    // Payload builders
    // ===========================
    private String payloadText(String text) {
        try {
            return objectMapper.writeValueAsString(
                    Map.of(
                            "schema_version", 1,
                            "content", Map.of("text", text)
                    )
            );
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String payloadTextAndData(String text, Object data) {
        try {
            return objectMapper.writeValueAsString(
                    Map.of(
                            "schema_version", 1,
                            "content", Map.of(
                                    "text", text,
                                    "data", data
                            )
                    )
            );
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ===========================
    // Response builders
    // ===========================
    private String extractTextFromPayload(String payload) {
        if (payload == null) return "";
        try {
            JsonNode node = objectMapper.readTree(payload);
            return node.at("/content/text").asText("");
        } catch (Exception e) {
            return "";
        }
    }

    private ChatResponse.PlanDto extractLatestPlanDto(List<MessageDao.MessageRow> rows) {
        try {
            for (int i = rows.size() - 1; i >= 0; i--) {
                MessageDao.MessageRow r = rows.get(i);
                if (!"assistant".equalsIgnoreCase(r.role())) continue;
                if (!"PLAN_CREATION".equalsIgnoreCase(r.aiType())) continue;
                if (r.payload() == null) continue;

                JsonNode root = objectMapper.readTree(r.payload());
                JsonNode data = root.at("/content/data");
                if (data.isMissingNode() || data.isNull()) continue;

                String goalTitle = data.path("goal_title").asText(null);

                GoalCategory goalCategory =
                        GoalCategory.from(data.path("goal_category").asText(null));

                Integer horizonDays = data.path("horizon_days").isInt()
                        ? data.path("horizon_days").asInt()
                        : null;

                JsonNode stepsNode = data.path("steps");
                if (!stepsNode.isArray()) continue;

                List<ChatResponse.PlanStepDto> steps = new ArrayList<>();
                for (JsonNode s : stepsNode) {
                    Integer order = s.path("order").isInt() ? s.path("order").asInt() : null;

                    String stepTitle = s.path("step_title").asText(null);
                    String stepContent = s.path("step_content").asText(null);
                    String frequency = s.path("frequency").asText(null);
                    String whenText = s.path("when_text").asText(null);

                    String scheduledTime = s.path("scheduled_time").asText(null);
                    String difficulty = s.path("difficulty").asText(null);
                    String metric = s.path("metric").asText(null);

                    Integer gracePeriodMinutes = s.path("grace_period_minutes").isInt()
                            ? s.path("grace_period_minutes").asInt()
                            : null;

                    Integer rewardPoint = rewardPointOf(difficulty);

                    steps.add(new ChatResponse.PlanStepDto(
                            order,
                            stepTitle,
                            stepContent,
                            frequency,
                            whenText,
                            scheduledTime,
                            difficulty,
                            metric,
                            rewardPoint,
                            gracePeriodMinutes
                    ));
                }

                return new ChatResponse.PlanDto(goalTitle, goalCategory.name(), horizonDays, steps);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private ChatResponse buildResponse(Long conversationId) {
        List<MessageDao.MessageRow> rows = messageDao.findMessages(conversationId);

        List<ChatResponse.MessageDto> msgs = rows.stream()
                .map(r -> new ChatResponse.MessageDto(
                        r.role(),
                        r.aiType(),
                        extractTextFromPayload(r.payload()),
                        r.createdAt()
                ))
                .toList();

        ChatResponse.PlanDto plan = extractLatestPlanDto(rows);
        return new ChatResponse(conversationId, msgs, plan);
    }
}