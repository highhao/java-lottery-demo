package com.robinstech.application.dao.projection;

import java.util.UUID;

/** 一次抽獎中同獎品的數量。 */
public interface DrawSummaryProjection {
    UUID getRequestId();
    Long getPrizeId();
    String getPrizeName();
    long getTotal();
}
