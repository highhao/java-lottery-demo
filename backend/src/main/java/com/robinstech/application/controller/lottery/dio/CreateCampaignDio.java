package com.robinstech.application.controller.lottery.dio;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 新活動名稱。 */
@Schema(description = "建立共用活動的輸入")
public record CreateCampaignDio(@Schema(description = "活動名稱") @NotBlank @Size(max = 100) String name) {
}
