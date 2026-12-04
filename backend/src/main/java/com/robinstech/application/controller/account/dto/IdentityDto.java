package com.robinstech.application.controller.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 目前登入的訪客或會員身分。 */
@Schema(description = "目前使用者身分")
public record IdentityDto(
        @Schema(description = "身分類型：GUEST 或 MEMBER") String identity,
        @Schema(description = "畫面顯示名稱") String displayName) {
}
