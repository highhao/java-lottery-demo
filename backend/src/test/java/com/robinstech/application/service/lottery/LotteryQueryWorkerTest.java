package com.robinstech.application.service.lottery;

import com.robinstech.application.dao.entity.DrawRequestDo;
import com.robinstech.application.dao.entity.DrawResultDo;
import com.robinstech.application.dao.projection.DrawSummaryProjection;
import com.robinstech.application.worker.lottery.CampaignDataWorker;
import com.robinstech.application.worker.lottery.DrawDataWorker;
import com.robinstech.application.worker.lottery.LotteryQueryWorker;
import com.robinstech.application.worker.lottery.PrizeDataWorker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LotteryQueryWorkerTest {
    private final DrawDataWorker data = mock(DrawDataWorker.class);
    private final LotteryQueryWorker worker = new LotteryQueryWorker(mock(CampaignDataWorker.class), mock(PrizeDataWorker.class), data);

    @Test
    @DisplayName("紀錄以抽獎請求分頁，第十一筆只用於判斷下一頁")
    void historyGroupsRequests() {
        final UUID id = UUID.randomUUID();
        final var records = IntStream.range(0, 11).mapToObj(index -> {
            final var request = mock(DrawRequestDo.class);
            when(request.getId()).thenReturn(index == 0 ? id : UUID.randomUUID());
            when(request.getCreatedAt()).thenReturn(Instant.EPOCH);
            when(request.getDrawCount()).thenReturn(3);
            return request;
        }).toList();
        final var summary = mock(DrawSummaryProjection.class);
        when(summary.getRequestId()).thenReturn(id);
        when(summary.getPrizeId()).thenReturn(null);
        when(summary.getPrizeName()).thenReturn("No prize");
        when(summary.getTotal()).thenReturn(3L);
        when(data.history(1L, "member", 0)).thenReturn(records);
        when(data.summaries(anyList())).thenReturn(List.of(summary));
        final var page = worker.history(1L, "member", 0);
        assertEquals(10, page.items().size());
        assertTrue(page.hasNext());
        assertEquals(3, page.items().get(0).drawCount());
        assertEquals("銘謝惠顧", page.items().get(0).summary().get(0).prizeName());
        assertEquals(3, page.items().get(0).summary().get(0).count());
    }

    @Test
    @DisplayName("展開明細時只取一頁並標示未中獎")
    void detailsArePaged() {
        final UUID id = UUID.randomUUID();
        final var result = mock(DrawResultDo.class);
        when(result.getSequence()).thenReturn(1);
        when(result.getPrizeId()).thenReturn(null);
        when(data.details(1L, "member", id, 0)).thenReturn(List.of(result));
        final var page = worker.historyDetails(1L, "member", id, 0);
        assertFalse(page.hasNext());
        assertFalse(page.items().get(0).won());
        assertEquals("銘謝惠顧", page.items().get(0).prizeName());
    }
}
