package com.robinstech.application.controller.account.dio;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 帳號與密碼的輸入規則由 API 驗證。
 */
@Schema(description = "會員登入或註冊資料")
public record AccountAccessDio(
        @Schema(description = "3 至 32 位英文字母、數字或底線")
        @NotNull(message = "帳號須為 3 至 32 位英數字或底線")
        @Pattern(regexp = "[A-Za-z0-9_]{3,32}", message = "帳號須為 3 至 32 位英數字或底線") String username,
        @Schema(description = "8 至 64 位非空白英文、數字或符號", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotNull(message = "密碼須為 8 至 64 位非空白英文、數字或符號")
        @Size(min = 8, max = 64, message = "密碼須為 8 至 64 位非空白英文、數字或符號")
        @Pattern(regexp = "[\\x21-\\x7E]+", message = "密碼須為 8 至 64 位非空白英文、數字或符號") String password) {
}
