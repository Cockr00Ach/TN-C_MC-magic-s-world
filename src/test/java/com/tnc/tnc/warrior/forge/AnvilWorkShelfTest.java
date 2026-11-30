package com.tnc.tnc.warrior.forge;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AnvilWorkShelfTest {
    @Test void absenceMustSpanAFullMinuteAndReturningRestartsTheGracePeriod() {
        long since = AnvilWorkShelf.absenceSince(-1, 440, false);
        assertEquals(440, since);
        assertEquals(since, AnvilWorkShelf.absenceSince(since, 1600, false));
        assertFalse(AnvilWorkShelf.due(since, 1639));
        assertTrue(AnvilWorkShelf.due(since, 1640));
        since = AnvilWorkShelf.absenceSince(since, 1640, true);
        assertEquals(-1, since);
        assertFalse(AnvilWorkShelf.due(since, 4000));
        since = AnvilWorkShelf.absenceSince(since, 4080, false);
        assertEquals(4080, since);
        assertFalse(AnvilWorkShelf.due(since, 4100));
    }

    @Test void clockRollbackStartsAFreshMinute() {
        long reset = AnvilWorkShelf.absenceSince(5000, 10, false);
        assertEquals(10, reset);
        assertFalse(AnvilWorkShelf.due(reset, 1209));
        assertTrue(AnvilWorkShelf.due(reset, 1210));
    }
}
