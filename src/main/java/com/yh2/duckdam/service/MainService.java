package com.yh2.duckdam.service;

import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.MainDAO;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.MainResponse;
import com.yh2.duckdam.entity.MainGoalSteps;
import com.yh2.duckdam.entity.MainTodoList;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MainService {
    private final UserDAO userDAO;
    private final JwtConfig jwtConfig;
    private final MainDAO mainDAO;

    public MainService(UserDAO userDAO, JwtConfig jwtConfig, MainDAO mainDAO) {
        this.userDAO = userDAO;
        this.jwtConfig = jwtConfig;
        this.mainDAO = mainDAO;
    }


    public MainResponse getMain(String token) {
        Long userId;
        try {
            if (token == null || token.length() < 7) {
                throw new RuntimeException("NO_USER");
            }
            userId = getUserId(token);
        } catch (Exception e) {
            throw new RuntimeException("NO_USER");
        }

        boolean isSetGoal = mainDAO.hasGoals(userId);

        // 골별 다음 스케줄들 조회
        List<MainGoalSteps> rawNextSteps = mainDAO.getNextGoalStepsByGoal(userId);
        // 요일/빈도 필터
        List<MainGoalSteps> filteredNextSteps = filterTodaySteps(rawNextSteps);
        // 🔥 goal별 가장 빠른 step 1개만
        filteredNextSteps = pickEarliestStepPerGoal(filteredNextSteps);

        // 타임아웃 스텝들 조회
        List<MainGoalSteps> rawTimeOutSteps = mainDAO.getTimeOutSteps(userId);
        List<MainGoalSteps> filteredTimeOutSteps = filterTodaySteps(rawTimeOutSteps);

        // todo 리스트
        LocalDate today = LocalDate.now();
        String todayDate = String.format("%d-%02d-%02d", today.getYear(), today.getMonthValue(), today.getDayOfMonth());
        List<MainTodoList> todoList = mainDAO.getTodaySchedules(userId, todayDate);

        return new MainResponse(isSetGoal, filteredNextSteps, filteredTimeOutSteps, todoList);
    }

    // 기존 필터링 로직 그대로 복구
    private List<MainGoalSteps> filterTodaySteps(List<MainGoalSteps> rawSteps) {
        List<MainGoalSteps> filteredSteps = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DayOfWeek dow = today.getDayOfWeek();
        String koreanDay = convertDayToKorean(dow);

        for (MainGoalSteps s : rawSteps) {
            String freq = s.getFrequency();
            if (freq == null) {
                continue;
            }
            if (freq.equalsIgnoreCase("DAILY")) {
                filteredSteps.add(s);
            } else if (freq.equalsIgnoreCase("WEEKLY") || freq.equalsIgnoreCase("3_PER_WEEK")) {
                String whenText = s.getWhenText();
                if (whenText != null && whenText.contains(koreanDay)) {
                    filteredSteps.add(s);
                }
            }
        }
        return filteredSteps;
    }

    // goal별로 가장 빠른 step만 남기는 메서드 추가
    private List<MainGoalSteps> pickEarliestStepPerGoal(List<MainGoalSteps> steps) {
        return steps.stream()
                .collect(Collectors.groupingBy(MainGoalSteps::getGoalTitle))
                .values()
                .stream()
                .map(list ->
                        list.stream()
                                .min(Comparator.comparing(MainGoalSteps::getScheduleTime))
                                .orElse(null)
                )
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(MainGoalSteps::getScheduleTime))
                .limit(10)
                .collect(Collectors.toList());
    }

    private Long getUserId(String token) {
        Claims claims = jwtConfig.getTokenClaims(token.substring(7));
        String strUserId = claims.getSubject();
        Long userId = Long.parseLong(strUserId);
        if (!userDAO.isMember(userId)) {
            throw new RuntimeException();
        }
        return userId;
    }

    private String convertDayToKorean(DayOfWeek dow) {
        switch (dow) {
            case MONDAY:
                return "월";
            case TUESDAY:
                return "화";
            case WEDNESDAY:
                return "수";
            case THURSDAY:
                return "목";
            case FRIDAY:
                return "금";
            case SATURDAY:
                return "토";
            case SUNDAY:
                return "일";
            default:
                return "";
        }
    }
}

