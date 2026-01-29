// package com.yh2.duckdam.dto;
package com.yh2.duckdam.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserBorderResponse {

    // 현재 착용 중인 테두리
    private Long equippedBorderId;
    private String equippedBorderImageUrl;

    // 사용자가 보유한 테두리 목록
    @Data
    public static class OwnedBorder {
        private Long borderId;
        private String imageUrl;
    }

    private List<OwnedBorder> ownedBorders;
}
