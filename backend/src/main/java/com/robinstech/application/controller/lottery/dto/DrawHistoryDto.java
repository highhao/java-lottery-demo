package com.robinstech.application.controller.lottery.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** 一次抽獎請求及獎項彙總。 */
@Schema(description = "一次抽獎紀錄")
public record DrawHistoryDto(
        @Schema(description = "請求識別碼") UUID requestId,
        @Schema(description = "抽獎時間") Instant createdAt,
        @Schema(description = "抽獎次數") int drawCount,
        @Schema(description = "獎項數量彙總") List<Summary> summary) {
    public record Summary(Long prizeId, String prizeName, boolean won, long count) { }
}
