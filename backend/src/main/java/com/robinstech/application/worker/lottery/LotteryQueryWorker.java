package com.robinstech.application.worker.lottery;

import com.robinstech.application.controller.lottery.dto.CampaignDto;
import com.robinstech.application.controller.lottery.dto.DrawHistoryDto;
import com.robinstech.application.controller.lottery.dto.DrawHistoryPageDto;
import com.robinstech.application.controller.lottery.dto.DrawHistoryDetailPageDto;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** 共用活動與抽獎紀錄查詢。 */
@Component
@RequiredArgsConstructor
public class LotteryQueryWorker {
    private final CampaignDataWorker campaignDataWorker;
    private final PrizeDataWorker prizeDataWorker;
    private final DrawDataWorker drawDataWorker;

    public CampaignDto campaign(final long campaignId, final String username) {
        final var prizes = prizeDataWorker.prizes(campaignId).stream()
                .map(prize -> new CampaignDto.Prize(prize.id(), prize.name(),
                        BigDecimal.valueOf(prize.weight(), 2), prize.stock()))
                .toList();
        final var campaign = campaignDataWorker.campaign(campaignId);
        final int limit = campaign.getMaxDrawsPerUser();
        return new CampaignDto(campaignId, campaign.getName(), prizes, drawDataWorker.remaining(campaignId, username, limit),
                BigDecimal.valueOf(campaign.getNoPrizeProbability(), 2),
                limit,
                campaignDataWorker.isOwner(campaignId, username));
    }

    public DrawHistoryPageDto history(final long campaignId, final String username, final int page) {
        final var records = drawDataWorker.history(campaignId, username, page);
        final var shown = records.stream().limit(10).toList();
        final var grouped = drawDataWorker.summaries(shown.stream().map(item -> item.getId()).toList()).stream()
                .collect(Collectors.groupingBy(item -> item.getRequestId()));
        final var items = shown.stream().map(item -> new DrawHistoryDto(item.getId(), item.getCreatedAt(), item.getDrawCount(),
                grouped.getOrDefault(item.getId(), List.of()).stream()
                        .map(summary -> new DrawHistoryDto.Summary(summary.getPrizeId(),
                                summary.getPrizeId() == null ? "銘謝惠顧" : summary.getPrizeName(),
                                summary.getPrizeId() != null, summary.getTotal())).toList()))
                .toList();
        return new DrawHistoryPageDto(items, page, records.size() > 10);
    }

    public DrawHistoryDetailPageDto historyDetails(final long campaignId, final String username,
                                                    final UUID requestId, final int page) {
        final var records = drawDataWorker.details(campaignId, username, requestId, page);
        final var items = records.stream().limit(10).map(item -> new DrawHistoryDetailPageDto.Item(
                item.getSequence(), item.getPrizeId(), item.getPrizeId() == null ? "銘謝惠顧" : item.getPrizeName(),
                item.getPrizeId() != null)).toList();
        return new DrawHistoryDetailPageDto(items, page, records.size() > 10);
    }
}
