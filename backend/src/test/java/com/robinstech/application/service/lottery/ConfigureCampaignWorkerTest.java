package com.robinstech.application.service.lottery;

import com.robinstech.application.worker.lottery.ConfigureCampaignWorker;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.controller.lottery.dio.ProbabilityConfigDio;
import com.robinstech.application.worker.lottery.CampaignDataWorker;
import com.robinstech.application.worker.lottery.PrizeDataWorker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConfigureCampaignWorkerTest {
    private final CampaignDataWorker campaignDataWorker = mock(CampaignDataWorker.class);
    private final PrizeDataWorker prizeDataWorker = mock(PrizeDataWorker.class);
    private final ConfigureCampaignWorker service = new ConfigureCampaignWorker(campaignDataWorker, prizeDataWorker);

    @Test
    @DisplayName("設定期間庫存已被抽走時拒絕舊資料，避免誤將庫存補回")
    void staleStockCannotOverwriteDraw() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(new PrizeDataWorker.Prize(1, "Gift", 5000, 4)));
        final var input = new ProbabilityConfigDio(3, List.of(
                new ProbabilityConfigDio.PrizeProbability(1, "Gift", 5, 5, new java.math.BigDecimal("50.00"))));
        assertEquals("LOT_002", assertThrows(BusinessException.class,
                () -> service.configure(1, input, "owner")).getCode());
        verify(prizeDataWorker, never()).updatePrizeConfiguration(anyLong(), anyLong(),
                org.mockito.ArgumentMatchers.anyString(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("非活動擁有者不可修改獎品設定")
    void nonOwnerCannotChangeConfiguration() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        final var input = new ProbabilityConfigDio(3,
                List.of(new ProbabilityConfigDio.PrizeProbability(1, "Gift", 1, 1, new java.math.BigDecimal("90.0"))));
        assertEquals("LOT_012", assertThrows(BusinessException.class,
                () -> service.configure(1, input, "other")).getCode());
        verify(prizeDataWorker, never()).updatePrizeConfiguration(anyLong(), anyLong(),
                org.mockito.ArgumentMatchers.anyString(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("獎品與銘謝惠顧合計百分之百時，整組設定可更新")
    void completeProbabilityConfigurationIsAccepted() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(new PrizeDataWorker.Prize(1, "Gift", 5000, 1)));
        final var input = new ProbabilityConfigDio(3,
                List.of(new ProbabilityConfigDio.PrizeProbability(1, "Gift", 1, 1, new java.math.BigDecimal("60.0"))));

        service.configure(1, input, "owner");

        verify(prizeDataWorker).updatePrizeConfiguration(1, 1, "Gift", 1, 6000);
        verify(campaignDataWorker).updateCampaignConfiguration(1, 4000, 3);
    }

    @Test
    @DisplayName("機率總和不等於百分之百時拒絕更新")
    void invalidProbabilityIsRejected() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(new PrizeDataWorker.Prize(1, "Gift", 5000, 1)));
        final var input = new ProbabilityConfigDio(3,
                List.of(new ProbabilityConfigDio.PrizeProbability(1, "Gift", 1, 1, new java.math.BigDecimal("100.01"))));

        assertEquals("LOT_011", assertThrows(BusinessException.class,
                () -> service.configure(1, input, "owner")).getCode());
        verify(prizeDataWorker, never()).updatePrizeConfiguration(anyLong(), anyLong(), org.mockito.ArgumentMatchers.anyString(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("獎品識別碼重複時，即使機率總和正確也拒絕更新")
    void duplicatePrizeIdIsRejected() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(
                new PrizeDataWorker.Prize(1, "A", 5000, 1),
                new PrizeDataWorker.Prize(2, "B", 4000, 1)));
        final var input = new ProbabilityConfigDio(3, List.of(
                new ProbabilityConfigDio.PrizeProbability(1, "Gift", 1, 1, new java.math.BigDecimal("45.0")),
                new ProbabilityConfigDio.PrizeProbability(1, "Gift", 1, 1, new java.math.BigDecimal("45.0"))));

        assertEquals("LOT_011", assertThrows(BusinessException.class,
                () -> service.configure(1, input, "owner")).getCode());
        verify(prizeDataWorker, never()).updatePrizeConfiguration(anyLong(), anyLong(), org.mockito.ArgumentMatchers.anyString(), anyInt(), anyInt());
    }
    @Test
    @DisplayName("重複獎品名稱不得保存，避免觸發資料庫唯一約束")
    void duplicatePrizeNamesAreRejected() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(
                new PrizeDataWorker.Prize(1, "A", 4500, 1),
                new PrizeDataWorker.Prize(2, "B", 4500, 1)));
        final var input = new ProbabilityConfigDio(3, List.of(
                new ProbabilityConfigDio.PrizeProbability(1, "重複", 1, 1, new java.math.BigDecimal("30.00")),
                new ProbabilityConfigDio.PrizeProbability(2, "重複", 1, 1, new java.math.BigDecimal("40.00"))));
        assertEquals("LOT_004", assertThrows(BusinessException.class,
                () -> service.configure(1, input, "owner")).getCode());
        verify(campaignDataWorker, never()).updateCampaignConfiguration(anyLong(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("獎品名稱不可使用銘謝惠顧的保留文字")
    void reservedNameIsRejected() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(new PrizeDataWorker.Prize(1, "A", 9000, 1)));
        final var input = new ProbabilityConfigDio(3, List.of(
                new ProbabilityConfigDio.PrizeProbability(1, "No prize", 1, 1, new java.math.BigDecimal("90.00"))));
        assertEquals("LOT_003", assertThrows(BusinessException.class,
                () -> service.configure(1, input, "owner")).getCode());
    }

    @Test
    @DisplayName("不同獎品不可設定相同的中獎機率")
    void duplicateProbabilityIsRejected() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(
                new PrizeDataWorker.Prize(1, "A", 4500, 1), new PrizeDataWorker.Prize(2, "B", 3500, 1)));
        final var input = new ProbabilityConfigDio(3, List.of(
                new ProbabilityConfigDio.PrizeProbability(1, "A", 1, 1, new java.math.BigDecimal("30.00")),
                new ProbabilityConfigDio.PrizeProbability(2, "B", 1, 1, new java.math.BigDecimal("30.0"))));
        assertEquals("LOT_001", assertThrows(BusinessException.class,
                () -> service.configure(1, input, "owner")).getCode());
    }

    @Test
    @DisplayName("不同獎品可在一次設定中交換名稱")
    void prizeNamesCanBeSwapped() {
        when(campaignDataWorker.lockCampaignForConfiguration(1)).thenReturn(true);
        when(campaignDataWorker.isOwner(1, "owner")).thenReturn(true);
        when(prizeDataWorker.lockPrizes(1)).thenReturn(List.of(
                new PrizeDataWorker.Prize(1, "A", 4500, 5),
                new PrizeDataWorker.Prize(2, "B", 3500, 3)));
        final var input = new ProbabilityConfigDio(3, List.of(
                new ProbabilityConfigDio.PrizeProbability(1, "B", 5, 5, new java.math.BigDecimal("45.00")),
                new ProbabilityConfigDio.PrizeProbability(2, "A", 3, 3, new java.math.BigDecimal("35.00"))));

        service.configure(1, input, "owner");

        final var ordered = org.mockito.Mockito.inOrder(prizeDataWorker);
        ordered.verify(prizeDataWorker).updatePrizeConfiguration(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.argThat(name -> name.startsWith("__swap_")), org.mockito.ArgumentMatchers.eq(5), org.mockito.ArgumentMatchers.eq(4500));
        ordered.verify(prizeDataWorker).updatePrizeConfiguration(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(2L),
                org.mockito.ArgumentMatchers.argThat(name -> name.startsWith("__swap_")), org.mockito.ArgumentMatchers.eq(3), org.mockito.ArgumentMatchers.eq(3500));
        ordered.verify(prizeDataWorker).updatePrizeConfiguration(1, 1, "B", 5, 4500);
        ordered.verify(prizeDataWorker).updatePrizeConfiguration(1, 2, "A", 3, 3500);
    }

}
