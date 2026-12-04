package com.robinstech.application.controller.lottery.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

/** 抽獎結果依抽取順序排列，相同請求重試會回傳相同結果。 */
@Schema(description = "抽獎結果")
public record DrawDto(
        @Schema(description = "請求識別碼") UUID requestId,
        @Schema(description = "依抽取順序排列的結果") List<Result> results) {
    @Schema(description = "單次抽獎結果")
    public record Result(Long prizeId, String prizeName, boolean won) { }
}
