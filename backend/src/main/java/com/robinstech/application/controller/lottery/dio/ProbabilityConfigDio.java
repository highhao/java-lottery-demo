package com.robinstech.application.controller.lottery.dio;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** API 機率使用百分比，最多兩位小數。 */
@Schema(description = "活動獎品及抽獎次數設定")
public record ProbabilityConfigDio(
        @Schema(description = "每位參加者的抽獎上限") @Min(1) int maxDrawsPerUser,
        @Schema(description = "完整獎品設定") @NotEmpty List<@NotNull @Valid PrizeProbability> prizes) {
    @Schema(description = "單一獎品設定")
    public record PrizeProbability(
            @Schema(description = "獎品識別碼") @Min(1) long prizeId,
            @Schema(description = "獎品名稱") @NotBlank @Size(max = 100) String name,
            @Schema(description = "設定的剩餘庫存") @Min(0) int stock,
            @Schema(description = "讀取設定時的庫存，用於檢查期間是否發生扣庫存") @NotNull @Min(0) Integer expectedStock,
            @Schema(description = "中獎機率（百分比）")
            @NotNull @DecimalMin("0.01") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal probability) {
    }
}
