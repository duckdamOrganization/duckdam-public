package com.yh2.duckdam.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class Todolist {
    private Long id;
    private Long userId;
    private String title;
    private String repeatPattern;
    private String alarmTime;
    private String alarmSetting;
    private String scheduleDate;
    private Boolean isComplete;


    public void update(String title,
                       String repeatPattern,
                       String alarmTime,
                       String alarmSetting,
                       String scheduleDate) {
        // 제목은 null 이 아닐 때만 변경
        if (title != null) {
            this.title = title;
        }

        // 반복 패턴도 null 이 아닐 때만 변경
        if (repeatPattern != null) {
            this.repeatPattern = repeatPattern;
        }

        // 알람 시간은 옵션 → null 이 오면 알람 해제
        this.alarmTime = alarmTime;

        this.alarmSetting = alarmSetting;

        // scheduleDate 는 필수 값이라고 가정 → 여기서는 null 허용 X
        if (scheduleDate != null) {
            this.scheduleDate = scheduleDate;
        }
    }
}
