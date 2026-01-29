package com.yh2.duckdam.service.notification;

import com.yh2.duckdam.dao.GoalStepNotificationLogDao;
import com.yh2.duckdam.dao.GoalStepsDao;
import com.yh2.duckdam.dao.UserFcmTokenDao;
import com.yh2.duckdam.dao.UserSettingDao;
import com.yh2.duckdam.entity.UserSetting;
import com.yh2.duckdam.service.FcmService;
import com.yh2.duckdam.util.WeekdayParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationSchedulerService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final GoalStepsDao goalStepsDao;
    private final UserSettingDao userSettingDao;
    private final GoalStepNotificationLogDao logDao;
    private final NotificationAiService aiService;
    private final UserFcmTokenDao userFcmTokenDao;
    private final FcmService fcmService;

    private static final long BEFORE_MINUTES = 10;

    @Scheduled(cron = "0 * * * * *") // 매 분
    public void run() {
        LocalDate today = LocalDate.now(KST);
        DayOfWeek todayDow = today.getDayOfWeek();
        LocalDateTime now = LocalDateTime.now(KST);

        var rows = goalStepsDao.findNotificationTargets(today);

        for (var row : rows) {
            if (row.scheduledTime() == null) continue;
            if (!isTodayTarget(row, todayDow)) continue;

            UserSetting setting = userSettingDao.findByUserId(row.userId());
            String aiMode = (setting.getAiMessageMode() == null || setting.getAiMessageMode().isBlank())
                    ? "NORMAL"
                    : setting.getAiMessageMode();

            LocalDateTime dueAt = LocalDateTime.of(today, row.scheduledTime());
            LocalDateTime beforeAt = dueAt.minusMinutes(BEFORE_MINUTES);
            LocalDateTime lateAt = dueAt.plusMinutes(Math.max(0, row.gracePeriodMinutes()));

            // ✅ 타입 우선순위: LATE > DUE > BEFORE (현재 시점에 해당되는 것 "하나만")
            if (row.gracePeriodMinutes() > 0 && !now.isBefore(lateAt)) {
                processIfInserted(row, today, lateAt, "LATE", aiMode, setting);
                continue;
            }

            if (!now.isBefore(dueAt)) {
                processIfInserted(row, today, dueAt, "DUE", aiMode, setting);
                continue;
            }

            if (!now.isBefore(beforeAt)) {
                processIfInserted(row, today, beforeAt, "BEFORE", aiMode, setting);
            }
        }
    }

    private void processIfInserted(
            GoalStepsDao.NotificationTargetRow row,
            LocalDate today,
            LocalDateTime targetAt,
            String type,
            String aiMode,
            UserSetting setting
    ) {
        // ✅ 여기서 중복이 완전히 차단됨 (DB가 방패) + logId 확보
        Long logId = logDao.insertCreatedIfAbsentReturnId(row, today, targetAt, type, aiMode);
        if (logId == null) return; // 이미 있으면 아무것도 하지 않음(=중복 생성 방지)

        String message = aiService.generateMessage(row, aiMode, type);
        logDao.markMessageCreated(row.goalStepId(), today, type, message);

        // push OFF면 저장까지만 하고 끝 (메인 화면은 그대로 조회 가능)
        if (setting.getIsPushOn() == null || !setting.getIsPushOn()) {
            logDao.markSkipped(row.goalStepId(), today, type, "push_off");
            return;
        }

        String token = userFcmTokenDao.findTokenByUserId(row.userId());
        if (token == null || token.isBlank()) {
            logDao.markSkipped(row.goalStepId(), today, type, "no_token");
            return;
        }

        try {
            // ✅ payload 구성
            Map<String, String> data = Map.of(
                    "type", "GOAL_STEP",
                    "goalId", String.valueOf(row.goalId()),
                    "goalStepId", String.valueOf(row.goalStepId()),
                    "notificationType", type,
                    "logId", String.valueOf(logId)
            );

            // ✅ data 포함해서 전송
            String msgId = fcmService.sendToToken(token, "Duckdam", message, data);
            logDao.markSent(row.goalStepId(), today, type, msgId);
        } catch (Exception e) {
            String reason = e.getMessage() == null ? "unknown" : e.getMessage();

            // ✅ SenderId mismatch면 토큰은 무조건 폐기 (재시도 의미 없음)
            if (reason.contains("SenderId mismatch")) {
                userFcmTokenDao.deleteByUserId(row.userId());
                logDao.markSkipped(row.goalStepId(), today, type, "token_sender_mismatch_deleted");
                return;
            }

            logDao.markFailed(row.goalStepId(), today, type, reason);
        }

    }

    private boolean isTodayTarget(GoalStepsDao.NotificationTargetRow row, DayOfWeek today) {
        if ("DAILY".equals(row.frequency())) return true;

        if ("WEEKLY".equals(row.frequency())) {
            Set<DayOfWeek> days = WeekdayParser.parse(row.whenText());
            return !days.isEmpty() && days.contains(today);
        }

        return false;
    }
}
