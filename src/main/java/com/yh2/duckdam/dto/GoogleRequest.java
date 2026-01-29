package com.yh2.duckdam.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class GoogleRequest
{
    private Integer age;
    private String gender;
    @Size(min = 2, max = 20)
    private String nickname;
    private List<String> type;
    private String comment;
}
