package com.yh2.duckdam.service;

import com.yh2.duckdam.config.JwtConfig;
import com.yh2.duckdam.dao.CalendarDAO;
import com.yh2.duckdam.dao.UserDAO;
import com.yh2.duckdam.dto.MonthScheduleResponse;
import com.yh2.duckdam.dto.TodayScheduleResponse;
import com.yh2.duckdam.entity.MonthSchedule;
import com.yh2.duckdam.entity.TodaySchedule;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CalendarService
{
    UserDAO userDAO;
    JwtConfig jwtConfig;
    CalendarDAO calendarDAO;

    public CalendarService(UserDAO userDAO, JwtConfig jwtConfig, CalendarDAO calendarDAO)
    {
        this.userDAO = userDAO;
        this.jwtConfig = jwtConfig;
        this.calendarDAO = calendarDAO;
    }

    public TodayScheduleResponse loadToday(String token, String year, String month, String day)
    {
        Long userId;

        try
        {
            if (token == null || token.length() < 7) {
                throw new RuntimeException("NO_USER");
            }
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        String todayDate = year + "-" + month + "-" + day;

        List<TodaySchedule> list = calendarDAO.loadToday(userId, todayDate);
        TodayScheduleResponse response = new TodayScheduleResponse();
        response.setDate(todayDate);
        response.setContent(list);
        return response;
    }

    public MonthScheduleResponse loadmonth(String token, String year, String month)
    {
        Long userId;

        try
        {
            if (token == null || token.length() < 7) {
                throw new RuntimeException("NO_USER");
            }
            userId = getUserId(token);
        } catch (Exception e)
        {
            throw new RuntimeException("NO_USER");
        }

        // ✅ 해당 월의 실제 마지막 날짜 계산
        String monthDate = String.format("%s-%02d", year, Integer.parseInt(month));

        List<MonthSchedule> scheduleList = calendarDAO.loadMonth(userId, monthDate);

        MonthScheduleResponse response = new MonthScheduleResponse(scheduleList);
        return response;
    }

    private Long getUserId(String token)
    {
        Claims claims = jwtConfig.getTokenClaims(token.substring(7));
        String strUserId = claims.getSubject();
        Long userId = Long.parseLong(strUserId);

        if (!userDAO.isMember(userId))
        {
            throw new RuntimeException();
        }

        return userId;
    }
}