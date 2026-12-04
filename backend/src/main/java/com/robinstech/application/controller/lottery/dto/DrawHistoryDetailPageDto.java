package com.robinstech.application.controller.lottery.dto;

import java.util.List;

/** 同一次抽獎的明細分頁，頁碼由零開始。 */
public record DrawHistoryDetailPageDto(List<Item> items, int page, boolean hasNext) {
    public record Item(int sequence, Long prizeId, String prizeName, boolean won) { }
}
