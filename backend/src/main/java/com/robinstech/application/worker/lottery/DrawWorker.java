package com.robinstech.application.worker.lottery;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.controller.lottery.dio.DrawDio;
import com.robinstech.application.controller.lottery.dto.DrawDto;
import com.robinstech.application.enums.ErrorCodeEnum;
import com.robinstech.application.worker.lottery.PrizeDataWorker.Prize;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

/**
 * 一個請求的資格、庫存和結果在同一個資料庫交易中提交。
 */
@Component
@RequiredArgsConstructor
public class DrawWorker {
    private final CampaignDataWorker campaignDataWorker;
    private final PrizeDataWorker prizeDataWorker;
    private final DrawDataWorker drawDataWorker;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public DrawDto request(final long campaignId, final String username, final DrawDio input) {
        final var existing = drawDataWorker.findRequest(input.requestId());
        if (existing.isPresent()) {
            return replay(campaignId, username, input, existing.get());
        }
        if (!campaignDataWorker.campaignActive(campaignId)) {
            throw new BusinessException(ErrorCodeEnum.CAMPAIGN_UNAVAILABLE);
        }
        if (!drawDataWorker.reserveRequest(input.requestId(), campaignId, username, input.count())) {
            return replay(campaignId, username, input, drawDataWorker.request(input.requestId()));
        }
        final int limit = campaignDataWorker.campaignDrawLimit(campaignId);
        if (!drawDataWorker.consumeDraws(campaignId, username, input.count(), limit)) {
            throw new BusinessException(ErrorCodeEnum.DRAW_LIMIT_EXCEEDED);
        }
        // 依獎品 ID 固定順序加鎖，避免多次抽獎反向取得鎖造成死鎖。
        final List<Prize> prizes = prizeDataWorker.lockPrizes(campaignId);
        if (prizes.isEmpty()) {
            throw new BusinessException(ErrorCodeEnum.NO_PRIZES);
        }
        final int noPrize = campaignDataWorker.noPrizeProbability(campaignId);
        final long total = prizes.stream().mapToLong(Prize::weight).sum() + noPrize;
        if (total != 10000) {
            throw new BusinessException(ErrorCodeEnum.INVALID_PROBABILITY);
        }
        for (int index = 0; index < input.count(); index++) {
            final Prize selected = PrizeSelector.select(prizes, random.nextLong(total));
            final boolean awarded = selected != null && prizeDataWorker.consumePrize(selected.id());
            drawDataWorker.saveResult(input.requestId(), index + 1, awarded ? selected.id() : null, awarded ? selected.name() : "No prize");
        }
        return result(input.requestId());
    }

    private DrawDto replay(final long campaignId, final String username, final DrawDio input,
                           final DrawDataWorker.Request previous) {
        if (previous.campaignId() != campaignId || !previous.username().equals(username) || previous.count() != input.count()) {
            throw new BusinessException(ErrorCodeEnum.REQUEST_CONFLICT);
        }
        return result(input.requestId());
    }

    private DrawDto result(final UUID requestId) {
        final var items = drawDataWorker.results(requestId).stream()
                .map(item -> new DrawDto.Result(item.prizeId(), item.prizeId() == null ? "銘謝惠顧" : item.prizeName(),
                        item.prizeId() != null))
                .toList();
        return new DrawDto(requestId, items);
    }
}
