package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.Element;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ElementalAccessoryRulesTest {
    @Test
    void sevenElementsHaveFiveTiersAndThreeSlots() {
        assertEquals(105, ElementalAccessoryContent.ALL.size());
        for (Element element : Element.values()) for (int tier = 1; tier <= 5; tier++) {
            for (var slot : ElementalAccessoryContent.Slot.values()) {
                final Element wantedElement = element;
                final int wantedTier = tier;
                final var wantedSlot = slot;
                long count = ElementalAccessoryContent.ALL.stream().filter(d -> d.element() == wantedElement && d.tier() == wantedTier && d.slot() == wantedSlot).count();
                assertEquals(1, count, element + " " + tier + " " + slot);
            }
        }
    }

    @Test
    void statsRiseWithoutOldElementStrengthField() {
        for (Element element : Element.values()) {
            int previousDamage = -1, previousPenetration = -1;
            for (int tier = 1; tier <= 5; tier++) {
                final Element wantedElement = element;
                final int wantedTier = tier;
                var head = ElementalAccessoryContent.ALL.stream().filter(d -> d.element() == wantedElement && d.tier() == wantedTier && d.slot() == ElementalAccessoryContent.Slot.HEAD).findFirst().orElseThrow();
                var neck = ElementalAccessoryContent.ALL.stream().filter(d -> d.element() == wantedElement && d.tier() == wantedTier && d.slot() == ElementalAccessoryContent.Slot.NECKLACE).findFirst().orElseThrow();
                assertTrue(head.damagePercent() > previousDamage);
                assertTrue(neck.penetrationPercent() > previousPenetration);
                assertFalse(head.detail().contains("元素强度"));
                previousDamage = head.damagePercent();
                previousPenetration = neck.penetrationPercent();
            }
        }
    }

    @Test
    void tierFiveIsImmuneAndOdditiesAreExtreme() {
        assertTrue(ElementalAccessoryContent.ALL.stream().filter(d -> d.tier() == 5).allMatch(ElementalAccessoryContent.Definition::immunity));
        assertTrue(ElementalAccessoryRules.SUNHEART.damagePercent() > 50);
        assertTrue(ElementalAccessoryRules.VOID_OATH.damagePercent() > 100);
        assertTrue(ElementalAccessoryRules.VOID_OATH.toughness() > .5f);
    }
}
