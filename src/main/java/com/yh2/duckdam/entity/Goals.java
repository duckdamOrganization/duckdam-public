package com.yh2.duckdam.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Goals {

    public Long id;
    public Long userId;
    public String title;
    public String category;
    public String status;
    public Long sourceConversationId;
    public LocalDate startDate;
    public LocalDate endDate;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;

}
