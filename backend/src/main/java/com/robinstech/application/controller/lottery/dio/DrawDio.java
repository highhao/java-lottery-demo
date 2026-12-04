package com.robinstech.application.controller.lottery.dio;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** requestId 由客戶端產生；重試相同操作必須沿用同一個 ID。 */
@Schema(description = "抽獎請求")
public record DrawDio(
        @Schema(description = "客戶端產生的請求識別碼，重試須沿用") @NotNull UUID requestId,
        @Schema(description = "抽獎次數，至少 1 次且不能超過活動剩餘次數", example = "1") @Min(1) int count) {
}
