package com.yh2.duckdam.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CertificationRequest {
    @NotNull(message = "일정 ID는 필수입니다")
    @Positive(message = "일정 ID는 양수여야 합니다")
    private Long scheduleId;           // 일정 ID

    @NotNull(message = "완료 단계는 필수입니다")
    @Min(value = 1, message = "단계는 1 이상이어야 합니다")
    @Max(value = 3, message = "단계는 3 이하여야 합니다")
    private Integer step;              // 완료 단계 (1·2·3단계)

    @NotNull(message = "획득 포인트는 필수입니다")
    @PositiveOrZero(message = "포인트는 0 이상이어야 합니다")
    private Integer gainedPoint;       // 총 +포인트

    @Size(max = 500, message = "후기는 500자 이내로 작성해주세요")
    private String review;             // 후기 내용 (최대 500자)

    private List<String> imageUrls;    // 업로드된 이미지 경로들 (최대 3장)

    @Size(max = 10, message = "태그는 최대 10개까지 가능합니다")
    private List<String> tags;         // 선택/입력한 태그들


}
