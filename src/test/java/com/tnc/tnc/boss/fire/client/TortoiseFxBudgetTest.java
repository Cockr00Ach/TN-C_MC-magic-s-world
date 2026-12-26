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
            assertEquals(0, TortoiseFxBudget.pillarCount(0, detail));
            assertTrue(TortoiseFxBudget.pillarCount(36, detail) > 0);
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

    @Test void sevenSimultaneousColumnsShareTheBudgetAndExpire() {
        var cols = new TortoiseFxBudget.Window[7];
        for (int i = 0; i < cols.length; i++) cols[i] = new TortoiseFxBudget.Window(TortoiseFxBudget.FLAME_LIFE);
        int peak = 0, total = 0;
        for (int tick = 0; tick < 160; tick++) {
            total = 0;
            for (var col : cols) {
                col.advance();
                total += col.alive();
            }
            for (var col : cols) {
                int requested = tick < 74 ? TortoiseFxBudget.pillarCount(36, 2) : 0;
                int emit = Math.min(requested, Math.min(TortoiseFxBudget.PER_COLUMN - col.alive(),
                        TortoiseFxBudget.ALL_COLUMNS - total));
                col.add(emit);
                total += emit;
            }
            peak = Math.max(peak, total);
        }
        assertEquals(TortoiseFxBudget.ALL_COLUMNS, peak);
        assertEquals(0, total);
    }
}
