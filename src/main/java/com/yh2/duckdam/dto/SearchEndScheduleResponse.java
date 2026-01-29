package com.yh2.duckdam.dto;

import com.yh2.duckdam.entity.EndSchedule;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class SearchEndScheduleResponse {
    private List<EndSchedule> data;
    private PaginationInfo pagination;

    public SearchEndScheduleResponse(List<EndSchedule> data) {
        this.data = data;
        this.pagination = new PaginationInfo();
    }
}
