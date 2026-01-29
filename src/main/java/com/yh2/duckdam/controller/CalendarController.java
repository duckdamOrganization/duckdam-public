package com.yh2.duckdam.controller;

import com.yh2.duckdam.dto.MonthScheduleResponse;
import com.yh2.duckdam.dto.TodayScheduleResponse;
import com.yh2.duckdam.service.CalendarService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CalendarController
{
    CalendarService calendarService;

    public CalendarController(CalendarService calendarService)
    {
        this.calendarService = calendarService;
    }


    @GetMapping("/duckdam/v1/loadtoday")
    public ResponseEntity<? extends Object> loadToday(@RequestHeader("Authorization") String token,
                      @RequestParam(value = "year", required = true) String year,
                      @RequestParam(value = "month", required = true) String month,
                      @RequestParam(value = "day", required = true) String day)
    {
        try
        {
            TodayScheduleResponse response = calendarService.loadToday(token, year, month, day);
            return ResponseEntity.status(200).body(response);
        } catch (Exception e)
        {
            if(e.getMessage() != null && e.getMessage().equals("NO_USER"))
            {
                return ResponseEntity.status(401).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }


    @GetMapping("/duckdam/v1/loadmonth")
    public ResponseEntity<? extends Object> loadmonth(@RequestHeader("Authorization") String token,
                     @RequestParam(value = "year", required = true) String year,
                     @RequestParam(value = "month", required = true) String month)
    {
        try
        {
            MonthScheduleResponse response = calendarService.loadmonth(token, year, month);
            return ResponseEntity.status(200).body(response);
        } catch (Exception e)
        {
            if(e.getMessage() != null && e.getMessage().equals("NO_USER"))
            {
                return ResponseEntity.status(401).build();
            }
            else
            {
                return ResponseEntity.status(400).build();
            }
        }
    }
}
