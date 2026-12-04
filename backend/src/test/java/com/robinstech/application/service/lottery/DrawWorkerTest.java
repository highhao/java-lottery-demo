package com.robinstech.application.service.lottery;

import com.robinstech.application.worker.lottery.DrawWorker;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.controller.lottery.dio.DrawDio;
import com.robinstech.application.worker.lottery.CampaignDataWorker;
import com.robinstech.application.worker.lottery.PrizeDataWorker;
import com.robinstech.application.worker.lottery.DrawDataWorker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DrawWorkerTest {
    private final CampaignDataWorker campaignDataWorker = mock(CampaignDataWorker.class);
    private final PrizeDataWorker prizeDataWorker = mock(PrizeDataWorker.class);
    private final DrawDataWorker drawDataWorker = mock(DrawDataWorker.class);
    private final DrawWorker service = new DrawWorker(campaignDataWorker, prizeDataWorker, drawDataWorker);

    @Test
    @DisplayName("活動結束後重試已完成請求，仍可讀取原結果")
    void completedRequestCanBeReplayedAfterCampaignEnds() {
        final UUID id = UUID.randomUUID();
        when(drawDataWorker.findRequest(id)).thenReturn(Optional.of(new DrawDataWorker.Request(1, "player", 1)));
        when(drawDataWorker.results(id)).thenReturn(List.of(new DrawDataWorker.Result(1L, "Gift")));
        assertEquals(List.of(new com.robinstech.application.controller.lottery.dto.DrawDto.Result(1L, "Gift", true)), service.request(1, "player", new DrawDio(id, 1)).results());
        verify(campaignDataWorker, never()).campaignActive(anyLong());
    }

    @Test
    @DisplayName("同一請求重試時返回已儲存結果，不重複扣除資格")
    void duplicateReturnsSavedResult() {
        final UUID id = UUID.randomUUID();
        when(campaignDataWorker.campaignActive(1)).thenReturn(true);
        when(drawDataWorker.reserveRequest(id, 1, "player", 1)).thenReturn(false);
        when(drawDataWorker.request(id)).thenReturn(new DrawDataWorker.Request(1, "player", 1));
        when(drawDataWorker.results(id)).thenReturn(List.of(new DrawDataWorker.Result(1L, "Gift")));
        assertEquals(List.of(new com.robinstech.application.controller.lottery.dto.DrawDto.Result(1L, "Gift", true)), service.request(1, "player", new DrawDio(id, 1)).results());
        verify(drawDataWorker, never()).consumeDraws(anyLong(), anyString(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("重試未中獎紀錄時回傳無獎品 ID 的結構化結果")
    void replayNoPrizeResult() {
        final UUID id = UUID.randomUUID();
        when(drawDataWorker.findRequest(id)).thenReturn(Optional.of(new DrawDataWorker.Request(1, "player", 1)));
        when(drawDataWorker.results(id)).thenReturn(List.of(new DrawDataWorker.Result(null, "No prize")));

        final var result = service.request(1, "player", new DrawDio(id, 1)).results().get(0);
        assertNull(result.prizeId());
        assertFalse(result.won());
        assertEquals("銘謝惠顧", result.prizeName());
    }

    @Test
    @DisplayName("相同請求編號搭配不同帳號時拒絕，不公開原結果")
    void duplicateWithDifferentOwnerIsRejected() {
        final UUID id = UUID.randomUUID();
        when(campaignDataWorker.campaignActive(1)).thenReturn(true);
        when(drawDataWorker.reserveRequest(id, 1, "player", 1)).thenReturn(false);
        when(drawDataWorker.request(id)).thenReturn(new DrawDataWorker.Request(1, "other", 1));
        assertEquals("LOT_008", assertThrows(BusinessException.class,
                () -> service.request(1, "player", new DrawDio(id, 1))).getCode());
        verify(drawDataWorker, never()).results(any());
    }

    @Test
    @DisplayName("資格不足時拒絕整筆請求，並不扣除獎品庫存")
    void insufficientEligibilityIsRejected() {
        final UUID id = UUID.randomUUID();
        when(campaignDataWorker.campaignActive(1)).thenReturn(true);
        when(drawDataWorker.reserveRequest(id, 1, "player", 5)).thenReturn(true);
        when(campaignDataWorker.campaignDrawLimit(1)).thenReturn(20);
        when(drawDataWorker.consumeDraws(1, "player", 5, 20)).thenReturn(false);
        assertEquals("LOT_010", assertThrows(BusinessException.class,
                () -> service.request(1, "player", new DrawDio(id, 5))).getCode());
        verify(prizeDataWorker, never()).lockPrizes(anyLong());
    }

    @Test
    @DisplayName("抽中已售罄獎品時記錄未中獎")
    void soldOutPrizeBecomesNoPrize() {
        final UUID id = UUID.randomUUID();
        when(campaignDataWorker.campaignActive(1)).thenReturn(true);
        when(drawDataWorker.reserveRequest(id, 1, "player", 1)).thenReturn(true);
        when(drawDataWorker.consumeDraws(1, "player", 1, 20)).thenReturn(true);
        when(campaignDataWorker.campaignDrawLimit(1)).thenReturn(20);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(new PrizeDataWorker.Prize(1, "Gift", 10000, 0)));
        service.request(1, "player", new DrawDio(id, 1));
        verify(drawDataWorker).saveResult(id, 1, null, "No prize");
    }
    @Test
    @DisplayName("活動不存在或已停用時不建立抽獎請求")
    void inactiveCampaignIsRejected() {
        final UUID id = UUID.randomUUID();
        assertEquals("LOT_006", assertThrows(BusinessException.class,
                () -> service.request(1, "player", new DrawDio(id, 1))).getCode());
        verify(drawDataWorker, never()).reserveRequest(any(), anyLong(), anyString(), anyInt());
    }

    @Test
    @DisplayName("獎品清單為空時拒絕抽獎")
    void emptyPrizeListIsRejected() {
        final UUID id = UUID.randomUUID();
        when(campaignDataWorker.campaignActive(1)).thenReturn(true);
        when(drawDataWorker.reserveRequest(id, 1, "player", 1)).thenReturn(true);
        when(campaignDataWorker.campaignDrawLimit(1)).thenReturn(20);
        when(drawDataWorker.consumeDraws(1, "player", 1, 20)).thenReturn(true);
        assertEquals("LOT_009", assertThrows(BusinessException.class,
                () -> service.request(1, "player", new DrawDio(id, 1))).getCode());
        verify(drawDataWorker, never()).saveResult(any(), anyInt(), any(), anyString());
    }

    @Test
    @DisplayName("機率總和不正確時不寫入中獎結果")
    void invalidDistributionIsRejected() {
        final UUID id = UUID.randomUUID();
        when(campaignDataWorker.campaignActive(1)).thenReturn(true);
        when(drawDataWorker.reserveRequest(id, 1, "player", 1)).thenReturn(true);
        when(campaignDataWorker.campaignDrawLimit(1)).thenReturn(20);
        when(drawDataWorker.consumeDraws(1, "player", 1, 20)).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(new PrizeDataWorker.Prize(1, "Gift", 9999, 1)));
        assertEquals("LOT_011", assertThrows(BusinessException.class,
                () -> service.request(1, "player", new DrawDio(id, 1))).getCode());
        verify(drawDataWorker, never()).saveResult(any(), anyInt(), any(), anyString());
    }

    @Test
    @DisplayName("相同請求編號但抽獎次數改變時拒絕")
    void duplicateWithDifferentCountIsRejected() {
        final UUID id = UUID.randomUUID();
        when(drawDataWorker.findRequest(id)).thenReturn(Optional.of(new DrawDataWorker.Request(1, "player", 1)));
        assertEquals("LOT_008", assertThrows(BusinessException.class,
                () -> service.request(1, "player", new DrawDio(id, 2))).getCode());
    }

}
