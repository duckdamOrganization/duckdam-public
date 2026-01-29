// =======================================================
// 1) MessageDao 수정: findLatestMessage 추가
// 파일: com.yh2.duckdam.dao.MessageDao
// =======================================================
package com.yh2.duckdam.dao;

import com.yh2.duckdam.client.AiMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class MessageDao {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public MessageDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insertMessage(
            Long conversationId,
            String role,
            String aiType,
            String payloadJson
    ) {
        String sql = """
                INSERT INTO conversation_message
                (conversation_id, role, ai_type, payload, created_at)
                VALUES (?, ?, ?, CAST(? AS JSON), ?)
                """;

        jdbcTemplate.update(
                sql,
                conversationId,
                role,
                aiType,
                payloadJson,
                LocalDateTime.now()
        );
    }

    public List<MessageRow> findMessages(Long conversationId) {
        String sql = """
                SELECT role, ai_type, payload, created_at
                FROM conversation_message
                WHERE conversation_id = ?
                ORDER BY created_at ASC, id ASC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                        new MessageRow(
                                rs.getString("role"),
                                rs.getString("ai_type"),
                                rs.getString("payload"),
                                rs.getTimestamp("created_at").toLocalDateTime()
                        ),
                conversationId
        );
    }

    public List<AiMessage> findAiMessages(Long conversationId) {
        String sql = """
            SELECT role, payload
            FROM conversation_message
            WHERE conversation_id = ?
            ORDER BY created_at ASC, id ASC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            String role = rs.getString("role");
            String payload = rs.getString("payload");

            String text = extractText(payload);
            return new AiMessage(role, text);
        }, conversationId);
    }

    public List<AiMessage> findAiMessagesLimit(Long conversationId, int limit) {
        String sql = """
        SELECT role, payload
        FROM conversation_message
        WHERE conversation_id = ?
        ORDER BY created_at DESC, id DESC
        LIMIT ?
        """;

        List<AiMessage> desc = jdbcTemplate.query(sql, (rs, rowNum) -> {
            String role = rs.getString("role");
            String payload = rs.getString("payload");
            String text = extractText(payload);
            return new AiMessage(role, text);
        }, conversationId, limit);

        java.util.Collections.reverse(desc);
        return desc;
    }

    // =======================================================
    // ✅ 추가: "마지막 메시지 1건"만 조회 (중복 방지 최적화용)
    // =======================================================
    public Optional<MessageRow> findLatestMessage(Long conversationId) {
        String sql = """
                SELECT role, ai_type, payload, created_at
                FROM conversation_message
                WHERE conversation_id = ?
                ORDER BY created_at DESC, id DESC
                LIMIT 1
                """;

        List<MessageRow> rows = jdbcTemplate.query(sql, (rs, rowNum) ->
                        new MessageRow(
                                rs.getString("role"),
                                rs.getString("ai_type"),
                                rs.getString("payload"),
                                rs.getTimestamp("created_at").toLocalDateTime()
                        ),
                conversationId
        );

        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private String extractText(String payload) {
        try {
            return objectMapper
                    .readTree(payload)
                    .at("/content/text")
                    .asText("");
        } catch (Exception e) {
            return "";
        }
    }

    public record MessageRow(
            String role,
            String aiType,
            String payload,
            java.time.LocalDateTime createdAt
    ) {}

    public String findLatestPlanCreationPayload(Long conversationId) {
        String sql = """
        SELECT payload
        FROM conversation_message
        WHERE conversation_id = ?
          AND role = 'assistant'
          AND ai_type = 'PLAN_CREATION'
        ORDER BY created_at DESC, id DESC
        LIMIT 1
        """;

        return jdbcTemplate.query(sql, rs -> rs.next() ? rs.getString("payload") : null, conversationId);
    }

    public boolean hasAnyPlanCreation(Long conversationId) {
        String sql = """
        SELECT 1
        FROM conversation_message
        WHERE conversation_id = ?
          AND role = 'assistant'
          AND ai_type = 'PLAN_CREATION'
        LIMIT 1
        """;

        return Boolean.TRUE.equals(
                jdbcTemplate.query(sql, rs -> rs.next() ? Boolean.TRUE : Boolean.FALSE, conversationId)
        );
    }

    /**
     * 커밋 완료 후 대화 로그를 정리하고 싶을 때 사용.
     * (conversation_id 기준으로 conversation_message 전체 삭제)
     */
    public void deleteByConversationId(Long conversationId) {
        String sql = "DELETE FROM conversation_message WHERE conversation_id = ?";
        jdbcTemplate.update(sql, conversationId);
    }
}
