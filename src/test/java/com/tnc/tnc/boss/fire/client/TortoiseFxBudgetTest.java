package com.tnc.tnc.boss.fire.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TortoiseFxBudgetTest {
    @Test void distanceAndOptionsPreserveTheCrest() {
        assertEquals(2, TortoiseFxBudget.detail(256, false, false));
        assertEquals(1, TortoiseFxBudget.detail(256, false, true));
        assertEquals(0, TortoiseFxBudget.detail(256, true, false));
        assertEquals(1, TortoiseFxBudget.detail(33*33, false, false));
        assertEquals(0, TortoiseFxBudget.detail(61*61, false, false));
        for (int detail = 0; detail <= 2; detail++) {
            assertTrue(TortoiseFxBudget.ringLayer(1, detail));
            assertEquals(0, TortoiseFxBudget.pillarAt(74, detail));
            assertTrue(TortoiseFxBudget.pillarAt(8, detail) > 0);
        }
        assertFalse(TortoiseFxBudget.ringLayer(0, 0));
        assertFalse(TortoiseFxBudget.ringLayer(2, 0));
    }

    @Test void fullColumnRecoversEvenWhenEveryTickIsThrottled() {
        var window = new TortoiseFxBudget.Window(TortoiseFxBudget.FLAME_LIFE);
        window.add(TortoiseFxBudget.PER_COLUMN);
        for (int tick = 1; tick < TortoiseFxBudget.FLAME_LIFE; tick++) {
            window.advance();
            assertEquals(TortoiseFxBudget.PER_COLUMN, window.alive());
        }
        window.advance();
        assertEquals(0, window.alive());
    }

    @Test void sevenSimultaneousColumnsStayVisibleThroughFadeAndExpire() {
        for (int detail = 0; detail <= 2; detail++) {
            var cols = new TortoiseFxBudget.Window[7];
            for (int i = 0; i < cols.length; i++) cols[i] = new TortoiseFxBudget.Window(TortoiseFxBudget.FLAME_LIFE);
            int total = 0;
            for (int tick = 0; tick < 120; tick++) {
                total = 0;
                int requested = TortoiseFxBudget.pillarAt(tick, detail);
                assertEquals(tick < TortoiseFxBudget.TOTAL_TICKS, requested > 0);
                for (var col : cols) {
                    col.advance();
                    col.add(requested);
                    assertTrue(col.alive() <= TortoiseFxBudget.PER_COLUMN);
                    total += col.alive();
                }
                assertTrue(total <= TortoiseFxBudget.ALL_COLUMNS);
            }
            assertEquals(0, total);
        }
    }
}
