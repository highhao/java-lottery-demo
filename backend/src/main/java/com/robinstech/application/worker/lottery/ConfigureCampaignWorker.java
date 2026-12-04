package com.robinstech.application.worker.lottery;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.controller.lottery.dio.ProbabilityConfigDio;
import com.robinstech.application.enums.ErrorCodeEnum;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ConfigureCampaignWorker {
    private final CampaignDataWorker campaignDataWorker;
    private final PrizeDataWorker prizeDataWorker;

    @Transactional
    public void configure(final long campaignId, final ProbabilityConfigDio input, final String actor) {
        if (!campaignDataWorker.lockCampaignForConfiguration(campaignId)) {
            throw new BusinessException(ErrorCodeEnum.CAMPAIGN_UNAVAILABLE);
        }
        if (!campaignDataWorker.isOwner(campaignId, actor)) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN_ACTIVITY);
        }
        final var current = prizeDataWorker.lockPrizes(campaignId);
        final long sum = validateConfiguration(input, current);
        final var names = input.prizes().stream().map(prize -> prize.name().trim()).collect(Collectors.toSet());
        renameConflictingPrizes(campaignId, input, current, names);
        for (final var prize : input.prizes()) {
            prizeDataWorker.updatePrizeConfiguration(campaignId, prize.prizeId(), prize.name().trim(), prize.stock(),
                    prize.probability().movePointRight(2).intValueExact());
        }
        campaignDataWorker.updateCampaignConfiguration(campaignId, (int) (10000 - sum), input.maxDrawsPerUser());
    }

    private long validateConfiguration(final ProbabilityConfigDio input, final List<PrizeDataWorker.Prize> current) {
        final var ids = input.prizes().stream()
                .map(ProbabilityConfigDio.PrizeProbability::prizeId).collect(Collectors.toSet());
        final long sum = input.prizes().stream()
                .mapToLong(prize -> prize.probability().movePointRight(2).longValueExact()).sum();
        if (sum > 10000 || ids.size() != input.prizes().size() || ids.size() != current.size()
                || current.stream().anyMatch(prize -> !ids.contains(prize.id()))) {
            throw new BusinessException(ErrorCodeEnum.INVALID_PROBABILITY);
        }
        // 防止設定畫面讀取後有人中獎，舊庫存覆寫已扣減的數量。
        if (current.stream().anyMatch(existing -> input.prizes().stream()
                .anyMatch(prize -> prize.prizeId() == existing.id()
                        && !Objects.equals(prize.expectedStock(), existing.stock())))) {
            throw new BusinessException(ErrorCodeEnum.STOCK_CHANGED);
        }
        final var probabilities = input.prizes().stream()
                .map(prize -> prize.probability().movePointRight(2).intValueExact())
                .collect(Collectors.toSet());
        if (probabilities.size() != input.prizes().size()) {
            throw new BusinessException(ErrorCodeEnum.DUPLICATE_PROBABILITY);
        }
        if (input.prizes().stream().anyMatch(prize -> prize.name().trim().equalsIgnoreCase("No prize")
                || prize.name().trim().equals("銘謝惠顧"))) {
            throw new BusinessException(ErrorCodeEnum.RESERVED_PRIZE_NAME);
        }
        final var names = input.prizes().stream().map(prize -> prize.name().trim()).collect(Collectors.toSet());
        if (names.size() != input.prizes().size()) {
            throw new BusinessException(ErrorCodeEnum.DUPLICATE_PRIZE_NAME);
        }
        return sum;
    }

    private void renameConflictingPrizes(final long campaignId, final ProbabilityConfigDio input,
                                        final List<PrizeDataWorker.Prize> current, final Set<String> names) {
        // 同一交易內先暫存需交換的名稱，避免逐筆更新時撞上資料庫唯一約束。
        final var requestedPrizes = input.prizes().stream()
                .collect(Collectors.toMap(ProbabilityConfigDio.PrizeProbability::prizeId, prize -> prize));
        for (final var existing : current) {
            final String requestedName = requestedPrizes.get(existing.id()).name().trim();
            if (!existing.name().equals(requestedName) && names.contains(existing.name())) {
                String temporaryName;
                do {
                    temporaryName = "__swap_" + UUID.randomUUID();
                } while (names.contains(temporaryName)
                        || current.stream().map(PrizeDataWorker.Prize::name).anyMatch(temporaryName::equals));
                names.add(temporaryName);
                prizeDataWorker.updatePrizeConfiguration(campaignId, existing.id(), temporaryName,
                        existing.stock(), existing.weight());
            }
        }
    }
}
