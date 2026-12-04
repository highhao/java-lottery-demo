package com.robinstech.application.service.lottery;

import com.robinstech.application.worker.lottery.PrizeSelector;

import com.robinstech.application.worker.lottery.PrizeDataWorker.Prize;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.stream.Stream;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PrizeSelectorTest {
    @Test
    @DisplayName("逐一驗證一萬個落點，獎品與銘謝惠顧比例符合設定")
    void allTicketsMatchConfiguredDistribution() {
        final var prizes = List.of(new Prize(1, "A", 1, 1), new Prize(2, "B", 2999, 1),
                new Prize(3, "C", 4000, 1));
        final int[] counts = new int[4];
        for (int ticket = 0; ticket < 10000; ticket++) {
            final var selected = PrizeSelector.select(prizes, ticket);
            counts[selected == null ? 3 : (int) selected.id() - 1]++;
        }
        assertArrayEquals(new int[]{1, 2999, 4000, 3000}, counts);
    }

    @Test
    @DisplayName("各機率區間的起點、終點及銘謝惠顧邊界正確")
    void intervalBoundaries() {
        final var prizes = List.of(new Prize(1, "A", 2500, 1), new Prize(2, "B", 5000, 1));
        assertEquals(1, PrizeSelector.select(prizes, 0).id());
        assertEquals(1, PrizeSelector.select(prizes, 2499).id());
        assertEquals(2, PrizeSelector.select(prizes, 2500).id());
        assertEquals(2, PrizeSelector.select(prizes, 7499).id());
        assertNull(PrizeSelector.select(prizes, 7500));
        assertNull(PrizeSelector.select(prizes, 9999));
    }

    @Test
    @DisplayName("獎品機率百分之百時沒有銘謝惠顧區間")
    void fullPrizeProbability() {
        final var prizes = List.of(new Prize(1, "A", 10000, 1));
        assertEquals(1, PrizeSelector.select(prizes, 0).id());
        assertEquals(1, PrizeSelector.select(prizes, 9999).id());
    }
    @ParameterizedTest(name = "分布：{0} / {1} / {2} / {3}")
    @MethodSource("distributions")
    @DisplayName("逐一驗證不同機率分布的全部落點")
    void everyTicketMatchesMultipleDistributions(final int first, final int second, final int third, final int noPrize) {
        final var prizes = List.of(new Prize(1, "A", first, 1), new Prize(2, "B", second, 1),
                new Prize(3, "C", third, 1));
        final int[] actual = new int[4];
        for (int ticket = 0; ticket < 10000; ticket++) {
            final Prize selected = PrizeSelector.select(prizes, ticket);
            actual[selected == null ? 3 : (int) selected.id() - 1]++;
        }
        assertArrayEquals(new int[]{first, second, third, noPrize}, actual);
    }

    static Stream<org.junit.jupiter.params.provider.Arguments> distributions() {
        return Stream.of(
                org.junit.jupiter.params.provider.Arguments.of(2500, 2501, 4999, 0),
                org.junit.jupiter.params.provider.Arguments.of(1, 2, 3, 9994),
                org.junit.jupiter.params.provider.Arguments.of(3333, 3334, 3332, 1),
                org.junit.jupiter.params.provider.Arguments.of(123, 456, 789, 8632));
    }
}
