package com.yh2.duckdam.controller;


import com.yh2.duckdam.dto.ChatRequest;
import com.yh2.duckdam.dto.ChatResponse;
import com.yh2.duckdam.service.AiChatService;
import com.yh2.duckdam.service.PlanCommitService;
import com.yh2.duckdam.service.PlanEditService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/duckdam/v1/ai")
public class AiController {

    private final PlanCommitService planCommitService;
    private final AiChatService aiChatService;
    private final PlanEditService planEditService;

    public AiController(PlanCommitService planCommitService, AiChatService aiChatService, PlanEditService planEditService) {
        this.planCommitService = planCommitService;
        this.aiChatService = aiChatService;
        this.planEditService = planEditService;
    }

    /**
     * user 메시지 저장 → 히스토리 포함 AI 호출 → assistant 저장 → 대화 목록 반환
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request,
                                             Authentication authentication) {

        try {
            Long userId = Long.valueOf(authentication.getName());
            request.setUserId(userId);

            return ResponseEntity.ok(aiChatService.handleChat(request));

        } catch (IllegalArgumentException e) {
            // 요청값 문제
            return ResponseEntity.status(400).build();

        } catch (SecurityException e) {
            // 인증/권한 문제
            return ResponseEntity.status(403).build();

        } catch (Exception e) {
            // 나머지
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 특정 conversation의 메시지 목록 조회
     */
    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<ChatResponse> getMessages(@PathVariable Long conversationId) {

        try {
            return ResponseEntity.ok(aiChatService.getMessages(conversationId));

        } catch (IllegalStateException e) {
            // 존재하지 않거나 접근 불가
            return ResponseEntity.status(404).build();

        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    //
    @PostMapping("/conversations/{conversationId}/commit-plan")
    public ResponseEntity<Void> commitPlan(
            @PathVariable Long conversationId,
            Authentication authentication
    ) {
        try {
            Long userId = Long.valueOf(authentication.getName());
            planCommitService.commitLatestPlan(userId, conversationId);
            return ResponseEntity.ok().build();

        } catch (IllegalStateException e) {
            // 상태 안 맞음 (PLAN 없음, CONFIRM 아님 등)
            return ResponseEntity.status(409).build();

        } catch (SecurityException e) {
            // 소유자 아님
            return ResponseEntity.status(403).build();

        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }



    @PostMapping("/conversations/{conversationId}/edit-plan")
    public ResponseEntity<Void> editPlan(
            @PathVariable Long conversationId,
            Authentication authentication
    ) {
        try {
            Long userId = Long.valueOf(authentication.getName());
            planEditService.startEdit(userId, conversationId);
            return ResponseEntity.ok().build();

        } catch (IllegalStateException e) {
            // CONFIRMATION 아님 / PLAN 없음
            return ResponseEntity.status(409).build();

        } catch (SecurityException e) {
            // 소유자 아님
            return ResponseEntity.status(403).build();

        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

}