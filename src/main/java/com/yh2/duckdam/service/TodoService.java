package com.yh2.duckdam.service;


import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.TodoDAO;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.TodoRequest;
import com.yh2.duckdam.entity.Todolist;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TodoService {
   private final JwtConfig jwtConfig;
   private final UserDAO userDAO;
   private final TodoDAO todoDAO;



    public Todolist createSchedule(String title, String repeatPattern, String alarmTime, String alarmSetting, String scheduleDate, String token) {

        try {
            Long userId = getUserId(token); // ← 주어진 메서드 사용

            Todolist todo = new Todolist();
            todo.setUserId(userId);
            todo.setTitle(title);
            todo.setRepeatPattern(repeatPattern);
            todo.setAlarmTime(alarmTime);
            todo.setAlarmSetting(alarmSetting);
            todo.setScheduleDate(scheduleDate);


            return todoDAO.save(todo);

        } catch (IllegalArgumentException e) {
            // 예: 파라미터 형식 오류 등 → 컨트롤러에서 400으로 응답
            throw e;
        } catch (RuntimeException e) {
            // getUserId 에서 던진 RuntimeException 포함 → 500 으로 처리(또는 커스텀 분기)
            throw e;
        } catch (Exception e) {
            // 나머지 서버 에러
            throw new RuntimeException("ToDo 생성 중 서버 오류", e);
        }
    }

    private Long getUserId(String token) {
        Claims claims = jwtConfig.getTokenClaims(token.substring(7));
        // 유저아이디를 뽑아낸다. => 문자열
        String strUserId = claims.getSubject();
        // DB에는 bigint 이므로, 문자열 유저아이디를 Long 으로 변환한다.
        Long userId = Long.parseLong(strUserId);
        // 이 유저가 우리 디비에 있는 유저가 맞는지 확인.
        if (!userDAO.isMember(userId)) {
            throw new RuntimeException();
        }
        return userId;
    }

    public void updateSchedule(Long id, TodoRequest request, String token) {
        Long userId;
        try {
            userId = getUserId(token);
        } catch (Exception e) {
            // 컨트롤러에서 500/401 처리
            throw new RuntimeException("NO_USER");
        }
        // 빈 문자열이면 null로 변환 (날짜/시간 오류 대비)
        String alarmTime = (request.getAlarmTime() == null || request.getAlarmTime().isBlank())
                ? null : request.getAlarmTime();

        // 2) schedule_date는 반드시 값이 있어야 함
        String scheduleDate = request.getScheduleDate();
        if (scheduleDate == null || scheduleDate.isBlank()) {
            throw new IllegalArgumentException("schedule_date는 필수 값입니다.");
        }

        int result = todoDAO.updateSchedule(
                id,
                userId,
                request.getTitle(),
                request.getRepeatPattern(),
                alarmTime,
                request.getAlarmSetting(),
                scheduleDate
        );

        if (result == 0) {
            // 해당 id + userId 일정 없음 → 컨트롤러에서 400/404로 응답
            throw new RuntimeException("NO_SCHEDULE");
        }
    }

    public void updateComplete(Long id, String token)
    {
        Long userId;
        try {
            userId = getUserId(token);
        } catch (Exception e) {
            // 컨트롤러에서 500/401 처리
            throw new RuntimeException("NO_USER");
        }

        Todolist todolist = todoDAO.findByUserIdAndScheduleId(userId, id);

        if (todolist == null) {
            throw new RuntimeException("NO_SCHEDULE");
        }
        else
        {
            if(!todolist.getIsComplete())
            {
                // 완료되지 않은 일정
                todoDAO.updateCompleteTrue(id, userId);
            }
            else
            {
                // 완료된 일정
                todoDAO.updateCompleteFalse(id, userId);
            }
        }
    }

    public List<Todolist> getSchedules(String token) {

        Long userId;
        try {
            userId = getUserId(token);
        } catch (Exception e) {
            // 컨트롤러에서 500/401 처리
            throw new RuntimeException("NO_USER");
        }

        return todoDAO.findByUserId(userId);
    }

    public void deleteSchedule(Long id, String token) {
        Long userId;
        try {
            userId = getUserId(token);
        } catch (Exception e) {
            // 컨트롤러에서 500/401 처리
            throw new RuntimeException("NO_USER");
        }
            todoDAO.deleteSchedule(id, userId);


    }
}