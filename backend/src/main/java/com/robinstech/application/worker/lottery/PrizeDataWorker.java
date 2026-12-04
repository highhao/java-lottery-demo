package com.robinstech.application.worker.lottery;

import com.robinstech.application.dao.entity.PrizeDo;
import com.robinstech.application.dao.repository.PrizeRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** 獎品設定、庫存與交易中的鎖定操作。 */
@RequiredArgsConstructor
@Component
public class PrizeDataWorker {
    private final PrizeRepository prizes;

    public record Prize(long id, String name, int weight, int stock) {
    }

    public List<Prize> lockPrizes(final long id) {
        return prizes.findForUpdate(id).stream().map(this::toPrize).toList();
    }

    public List<Prize> prizes(final long id) {
        return prizes.findByCampaignIdOrderByIdAsc(id).stream().map(this::toPrize).toList();
    }

    public boolean consumePrize(final long id) {
        return prizes.consumeStock(id) == 1;
    }

    public void updatePrizeConfiguration(final long campaignId, final long prizeId, final String name,
                                         final int stock, final int probability) {
        prizes.configure(campaignId, prizeId, name, stock, probability);
    }

    private Prize toPrize(final PrizeDo prize) {
        return new Prize(prize.getId(), prize.getName(), prize.getWeight(), prize.getStock());
    }
}
