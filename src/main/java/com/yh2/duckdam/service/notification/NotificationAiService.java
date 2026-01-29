package com.yh2.duckdam.service.notification;

import com.yh2.duckdam.client.AiMessage;
import com.yh2.duckdam.client.OpenAiClient;
import com.yh2.duckdam.dao.GoalStepsDao.NotificationTargetRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationAiService {

    private final OpenAiClient openAiClient;

    /**
     * notificationType: BEFORE | DUE | LATE
     * aiMessageMode: SOFT | NORMAL | HARD (user_settings.ai_message_mode)
     */
    public String generateMessage(
            NotificationTargetRow row,
            String aiMessageMode,
            String notificationType
    ) {
        String toneRule = toneByMode(aiMessageMode);
        String timingContext = timingContextByType(notificationType);

        String system = """
        너는 'Duckdam' 앱의 오리 캐릭터다.
        아래 규칙을 반드시 지켜서 한국어로 답한다.
        - 한 문단
        - 2문장 이내
        - 욕설/비하/인신공격 금지
        - 과도한 공포/협박/모욕 금지
        """;

        String user = """
        [말투 규칙]
        %s

        [시간 문맥]
        %s

        [목표]
        %s

        [스텝]
        제목: %s
        내용: %s

        추가 규칙:
        - 스텝 내용(step_content)을 자연스럽게 포함할 것
        - 오리 캐릭터 느낌(예: '꽥')은 과하지 않게 0~1회만 사용
        - BEFORE면 반드시 '10분 후' 또는 '10분 남았다' 의미가 드러나야 함
        - LATE면 반드시 '이미 늦었다/지났다' 의미가 드러나야 함
        """.formatted(
                toneRule,
                timingContext,
                row.goalTitle(),
                row.stepTitle(),
                row.stepContent()
        );

        OpenAiClient.AiResult result = openAiClient.chat(List.of(
                new AiMessage("system", system),
                new AiMessage("user", user)
        ));

        // 혹시 모델이 공백/줄바꿈 많이 주면 트림만 해줌
        return result.text() == null ? "" : result.text().trim();
    }

    private String toneByMode(String mode) {
        return switch (mode) {
            case "SOFT" -> """
                부드럽고 인자하게 말한다.
                다정한 보호자처럼 격려한다.
                절대 다그치거나 명령조로 몰아붙이지 않는다.
                """;
            case "HARD" -> """
                단호하고 엄하게 말한다.
                잔소리하듯이 압박한다.
                변명할 여지를 주지 않는다.
                """;
            default -> """
                일반적인 말투로 말한다.
                과하지도 부족하지도 않게 담담하게 말한다.
                """;
        };
    }

    private String timingContextByType(String type) {
        return switch (type) {
            case "BEFORE" -> """
                아직 10분 남았다. 10분 후에는 반드시 시작해야 한다.
                지금은 준비를 시작하고, 시간 맞춰 바로 실행하도록 유도한다.
                """;
            case "LATE" -> """
                이미 정해진 시간을 지났다. 지금이라도 바로 시작해야 한다.
                변명하지 말고 즉시 실행하도록 촉구한다.
                """;
            default -> """
                지금이 실행 시간이다. 지금 바로 시작해야 한다.
                """;
        };
    }
}
