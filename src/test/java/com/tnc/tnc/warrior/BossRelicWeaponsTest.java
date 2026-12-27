package com.tnc.tnc.warrior;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class BossRelicWeaponsTest {
    @Test
    void allRelicsAreBossOnlyAndSplitIntoBlessingsAndCurses() {
        assertEquals(8, BossRelicWeapons.profiles().size());
        assertEquals(4, BossRelicWeapons.profiles().values().stream().filter(p -> !p.cursed()).count());
        assertEquals(4, BossRelicWeapons.profiles().values().stream().filter(BossRelicWeapons.Profile::cursed).count());
        BossRelicWeapons.profiles().forEach((id, profile) -> {
            assertTrue(BossRelicWeapons.isBossOnly(id));
            assertEquals(5, profile.rank());
            assertTrue(profile.chance() > 0 && profile.chance() < .25F);
        });
    }

    @Test
    void relicsAreNotCraftableByCatalogPolicy() {
        assertTrue(BossRelicWeapons.isBossOnly("skyfall_executioner"));
        assertTrue(BossRelicWeapons.isBossOnly("maledictus_blood_dao"));
        assertFalse(BossRelicWeapons.isBossOnly("dragon_sword"));
    }
}
