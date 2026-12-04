package com.robinstech.application.controller.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 建立訪客時回傳的識別憑證。 */
@Schema(description = "訪客識別憑證")
public record GuestTokenDto(@Schema(description = "訪客 Bearer token") String token) {
}
