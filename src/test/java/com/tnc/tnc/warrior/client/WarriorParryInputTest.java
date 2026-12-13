package com.tnc.tnc.warrior.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.warrior.client.WarriorParryInput.Action.*;

class WarriorParryInputTest {
    @Test void onePhysicalPressCannotRestartDuringSuccessfulGuardRecovery() {
        var input = new WarriorParryInput();
        assertTrue(input.begin(100));
        assertFalse(input.begin(104));
        assertEquals(NONE, input.update(true, true, 109));
        assertEquals(KEEPALIVE, input.update(true, true, 110));
        assertFalse(input.begin(112));
        assertEquals(RELEASE, input.update(false, true, 113));
        assertEquals(NONE, input.update(false, true, 114));
        assertTrue(input.begin(115));
    }

    @Test void focusOrWeaponLossReleasesOnceAndRequiresAReleasedButton() {
        var input = new WarriorParryInput();
        input.begin(10);
        assertEquals(RELEASE, input.update(true, false, 11));
        assertFalse(input.active());
        assertTrue(input.blocked());
        assertFalse(input.begin(12));
        assertEquals(NONE, input.update(true, true, 21));
        assertEquals(NONE, input.update(false, false, 22));
        assertTrue(input.begin(23));
    }

    @Test void anotherAttackCancelsTheParryWithoutRetriggeringHeldUse() {
        var input = new WarriorParryInput();
        input.begin(0);
        assertTrue(input.cancel(true));
        assertFalse(input.cancel(true));
        assertFalse(input.begin(4));
        assertEquals(NONE, input.update(false, true, 5));
        assertTrue(input.begin(6));
    }
}
