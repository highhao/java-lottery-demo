package com.robinstech.application.controller.lottery.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 目前使用者的抽獎紀錄分頁，頁碼由零開始。 */
@Schema(description = "抽獎紀錄分頁")
public record DrawHistoryPageDto(List<DrawHistoryDto> items, int page, boolean hasNext) { }
