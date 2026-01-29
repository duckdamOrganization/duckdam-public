package com.yh2.duckdam.dto;

import lombok.Data;

import java.util.List;

@Data
public class SearchEndScheduleRequest
{
    private int page;
    private String keyword; // 검색어
    private List<String> tags; // [운동 / 다이어트 / 공부 / 취미 / 파이낸스 / 기타] 등
}
