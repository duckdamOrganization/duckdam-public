package com.yh2.duckdam.controller;


import com.yh2.duckdam.dto.TodoRequest;
import com.yh2.duckdam.entity.Todolist;
import com.yh2.duckdam.service.TodoService;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequiredArgsConstructor
@RequestMapping("/duckdam/v1")
public class TodoController {
    @Autowired
    TodoService todoService;

    @PostMapping("/createSchedule")
    public ResponseEntity<?> createSchedule(
            @RequestBody TodoRequest request,
            @RequestHeader("Authorization") String token
    ) {
        try {   // 디버깅 로그 추가
            System.out.println("Token: " + token);
            String title = request.getTitle();
            String repeatPattern = request.getRepeatPattern();
            String alarmTime = request.getAlarmTime();         // 그대로 String
            String alarmSetting = request.getAlarmSetting();   // 그대로 String
            String scheduleDate = request.getScheduleDate();   // 그대로 String

            Todolist todo = todoService.createSchedule(
                    title,
                    repeatPattern,
                    alarmTime,
                    alarmSetting,
                    scheduleDate,
                    token
            );

            return ResponseEntity
                    .status(201)
                    .body(todo.getId());

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body("잘못된 요청: " + e.getMessage());
        } catch (RuntimeException e) {
            // 구체적 원인 출력
            e.printStackTrace();
            StackTraceElement[] stack = e.getStackTrace();
            return ResponseEntity.status(500).body("서버 오류: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }


    @PutMapping("/updateSchedule/{id}")
    public ResponseEntity<String> updateSchedule(
            @PathVariable("id") Long id,
            @RequestBody TodoRequest request,
            @RequestHeader("Authorization") String token
    ) {
        try {
                todoService.updateSchedule(id, request, token);
            // 요구사항: 수정 API지만 201 응답이면 여기서 바꾸면 됨
            return ResponseEntity.status(200).body("일정이 업데이트되었습니다.");
        } catch (IllegalArgumentException e) {
            // 400 Bad Request (컨트롤러에서 처리)
            return ResponseEntity.status(400).body("잘못된 요청: " + e.getMessage());
        } catch (RuntimeException e) {
            // 서비스에서 던진 NO_USER, NO_SCHEDULE 등
            String msg = e.getMessage();
            if ("NO_USER".equals(msg)) {
                return ResponseEntity.status(400).body("유효하지 않은 사용자입니다.");
            } else if ("NO_SCHEDULE".equals(msg)) {
                return ResponseEntity.status(400).body("해당 일정이 존재하지 않습니다.");
            }
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body("서버 오류: " + e.getClass().getSimpleName() + " - " + msg);
        }
    }

    @PutMapping("updateComplete")
    public ResponseEntity<String> updateComplete(
            @RequestParam("id") Long id,
            @RequestHeader("Authorization") String token
    )
    {
        try {
            todoService.updateComplete(id, token);
            // 요구사항: 수정 API지만 201 응답이면 여기서 바꾸면 됨
            return ResponseEntity.status(200).body("일정이 업데이트되었습니다.");
        } catch (IllegalArgumentException e) {
            // 400 Bad Request (컨트롤러에서 처리)
            return ResponseEntity.status(400).body("잘못된 요청: " + e.getMessage());
        } catch (RuntimeException e) {
            // 서비스에서 던진 NO_USER, NO_SCHEDULE 등
            String msg = e.getMessage();
            if ("NO_USER".equals(msg)) {
                return ResponseEntity.status(400).body("유효하지 않은 사용자입니다.");
            } else if ("NO_SCHEDULE".equals(msg)) {
                return ResponseEntity.status(400).body("해당 일정이 존재하지 않습니다.");
            }
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body("서버 오류: " + e.getClass().getSimpleName() + " - " + msg);
        }
    }

    @GetMapping("/getSchedules")
    public ResponseEntity<? extends Object> getSchedules(@RequestHeader("Authorization") String token) {
        try {
            java.util.List<Todolist> todos = todoService.getSchedules(token);
            return ResponseEntity.ok(todos);
        } catch (RuntimeException e) {
            String msg = e.getMessage();
            if ("NO_USER".equals(msg)) {
                return ResponseEntity.status(400).body("유효하지 않은 사용자입니다.");
            }
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body("서버 오류: " + e.getClass().getSimpleName() + " - " + msg);
        }
    }


    @DeleteMapping("/deleteSchedule/{id}")
    public ResponseEntity<Object> deleteSchedule(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String token
    ) {
        try {
            todoService.deleteSchedule(id, token);
            return ResponseEntity.status(204).body("일정이 삭제되었습니다.");
        } catch (RuntimeException e) {
            String msg = e.getMessage();
            if ("NO_USER".equals(msg)) {
                return ResponseEntity.status(400).body("유효하지 않은 사용자입니다.");
            } else if ("NO_SCHEDULE".equals(msg)) {
                return ResponseEntity.status(400).body("해당 일정이 존재하지 않습니다.");
            }
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body("서버 오류: " + e.getClass().getSimpleName() + " - " + msg);
            }
    }
}
