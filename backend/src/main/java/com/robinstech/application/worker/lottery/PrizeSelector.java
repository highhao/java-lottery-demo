package com.robinstech.application.worker.lottery;

import com.robinstech.application.worker.lottery.PrizeDataWorker.Prize;

import java.util.List;

/** 依序將亂數落點對應到獎品；未落在任何獎品區間即為銘謝惠顧。 */
public final class PrizeSelector {
    private PrizeSelector() { }

    public static Prize select(final List<Prize> prizes, final long ticket) {
        long remaining = ticket;
        for (final Prize prize : prizes) {
            if (remaining < prize.weight()) {
                return prize;
            }
            remaining -= prize.weight();
        }
        return null;
    }
}
