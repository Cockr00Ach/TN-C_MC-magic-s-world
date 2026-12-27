package com.tnc.tnc.casino.machine;

import java.util.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CasinoShopTest {
    @Test void dailySelectionIsStableAcrossReopensAndChangesAtDawn() {
        var pool = IntStream.range(0, 1000).boxed().toList();
        var today = CasinoShop.draw(pool, 4921, 45);
        assertEquals(12, new HashSet<>(today).size());
        assertEquals(today, CasinoShop.draw(pool, 4921, 45));
        assertNotEquals(today, CasinoShop.draw(pool, 4921, 46));
    }

    @Test void allEntriesCanAppearAndSmallPoolsDoNotRepeat() {
        var pool = IntStream.range(0, 100).boxed().toList();
        Set<Integer> seen = new HashSet<>();
        for (int day = 0; day < 300; day++) seen.addAll(CasinoShop.draw(pool, 42, day));
        assertEquals(new HashSet<>(pool), seen);
        assertEquals(3, CasinoShop.draw(List.of(1, 2, 3), 42, 0).size());
    }
}
