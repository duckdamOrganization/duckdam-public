package com.yh2.duckdam.util;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class WeekdayParser {

    private static final Map<String, DayOfWeek> MAP = Map.of(
            "월", DayOfWeek.MONDAY,
            "화", DayOfWeek.TUESDAY,
            "수", DayOfWeek.WEDNESDAY,
            "목", DayOfWeek.THURSDAY,
            "금", DayOfWeek.FRIDAY,
            "토", DayOfWeek.SATURDAY,
            "일", DayOfWeek.SUNDAY
    );

    public static Set<DayOfWeek> parse(String text) {
        if (text == null || text.isBlank()) return Set.of();

        Set<DayOfWeek> result = EnumSet.noneOf(DayOfWeek.class);

        if (text.contains("평일")) {
            result.addAll(List.of(
                    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
            ));
        }
        if (text.contains("주말")) {
            result.add(DayOfWeek.SATURDAY);
            result.add(DayOfWeek.SUNDAY);
        }

        for (var e : MAP.entrySet()) {
            if (text.contains(e.getKey())) result.add(e.getValue());
        }
        return result;
    }
}
