package com.robinstech.application.controller.lottery.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "活動獎品與目前使用者可抽獎次數")
public record CampaignDto(
        @Schema(description = "活動識別碼") long id,
        @Schema(description = "活動名稱") String name,
        @Schema(description = "活動獎品列表") List<Prize> prizes,
        @Schema(description = "目前使用者剩餘次數") int remaining,
        @Schema(description = "銘謝惠顧機率（百分比）") BigDecimal noPrizeProbability,
        @Schema(description = "活動每人抽獎上限") int maxDrawsPerUser,
        @Schema(description = "是否可以修改活動設定") boolean canConfigure) {
    @Schema(description = "活動獎品")
    public record Prize(
            @Schema(description = "獎品識別碼") long id,
            @Schema(description = "獎品名稱") String name,
            @Schema(description = "中獎機率（百分比）") BigDecimal probability,
            @Schema(description = "剩餘庫存") int stock) {
    }
}
