package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.Element;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ElementalAccessoryRulesTest {
    @Test
    void sevenElementsHaveFiveTiersAndSixSlots() {
        assertEquals(210, ElementalAccessoryContent.NORMAL.size());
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
    void everyFortuneHasASlotAndACostOrBenefit(){
        assertEquals(238,ElementalAccessoryContent.ALL.size());
        assertEquals(28,ElementalAccessoryContent.ADVENTURES.size());
        assertEquals(38,ElementalAccessoryLegacy.OLD.size());
        assertFalse(ElementalAccessoryLegacy.OLD.containsKey("jewelry:iron_ring"));
        for(var e:Element.values()){
            for(var fate:ElementalAccessoryContent.Fate.values()){
                if(fate==ElementalAccessoryContent.Fate.NORMAL)continue;
                var d=ElementalAccessoryContent.adventure(e,fate);
                var worn=java.util.List.of(d);
                assertTrue(d.adventure()&&!d.lore().isBlank());
                var t=ElementalAccessoryRules.totals(worn,e,false);
                assertEquals(d.damagePercent(),t.damage());
                assertEquals(fate==ElementalAccessoryContent.Fate.GAMBIT?2*t.damage():t.damage(),
                        ElementalAccessoryRules.totals(worn,e,true).damage());
                assertEquals(0,ElementalAccessoryRules.totals(java.util.List.of(),e,false).damage());
                if(fate==ElementalAccessoryContent.Fate.CURSE)assertTrue(t.damage()<0&&t.resistance()<0);
            }
        }
    }

    @Test void penetrationOnlyCountersActualProtection(){
        assertEquals(1f,ElementalAccessoryRules.multiplier(0,35,0,0),.0001);
        assertEquals(.85f,ElementalAccessoryRules.multiplier(0,15,30,0),.0001);
        assertEquals(.9f,ElementalAccessoryRules.multiplier(0,40,30,20)*.8f,.0001);
        assertEquals(1.5f,ElementalAccessoryRules.multiplier(0,10,-50,0),.0001);
        assertNull(ElementalAccessoryRules.school("minecraft:out_of_world"));
        assertNull(ElementalAccessoryRules.school("minecraft:player_attack"));
    }

    @Test void bossPoolsNeverIncludeMechanics(){
        for(String key:java.util.List.of("tnc:thunder_nail","tnc:flame_titan_fireball","tnc:dark_imp","tnc:angel","tnc:earth_pillar"))
            assertNull(ElementalAccessoryDrops.boss(key));
        var rng=net.minecraft.util.RandomSource.create(5);
        var elements=java.util.EnumSet.noneOf(Element.class);
        for(String id:java.util.List.of("yan_dark","flame_titan","water_leviathan","apollo","stone_lancer","canglan_warlord","dark_giant")){
            var boss=ElementalAccessoryDrops.boss("tnc:"+id);
            elements.add(boss.element());
            var outcomes=new java.util.HashSet<String>();
            for(int i=0;i<500;i++){
                var d=ElementalAccessoryDrops.choose(boss,rng);
                assertEquals(5,d.tier());
                assertSame(boss.element(),d.element());
                outcomes.add(d.id());
                outcomes.add(ElementalAccessoryDrops.fortune(boss.element(),rng).id());
            }
            assertEquals(10,outcomes.size());
        }
        assertEquals(7,elements.size());
    }
}
