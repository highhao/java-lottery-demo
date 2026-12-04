package com.robinstech.application.controller.lottery.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 活動選單項目。 */
@Schema(description = "可參加的活動")
public record CampaignSummaryDto(
        @Schema(description = "活動識別碼") long id,
        @Schema(description = "活動名稱") String name) {
}
