package com.tnc.tnc.magic;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ChargeRulesTest {
    @Test void excludeOriginalButIncludeStackedEnemiesAndBoundary() {
        assertFalse(ChargeRules.near(true,0));
        assertTrue(ChargeRules.near(false,0));
        assertTrue(ChargeRules.near(false,64));
        assertFalse(ChargeRules.near(false,64.01));
    }
    @Test void fractionalHitsAreNotRoundedDown() {
        assertEquals(30,ChargeRules.echo(100),.00001);
        assertEquals(.15,ChargeRules.echo(.5f),.00001);
    }
}
