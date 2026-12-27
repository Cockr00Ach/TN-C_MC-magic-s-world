package com.tnc.tnc.magic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ElementPassivesTest {
    @Test void everySameElementThirdTierUnlocksIndependently() {
        int tested=0,fire=0;
        for(var entry:SpellCatalog.all()) {
            if(entry.element()!=Element.LIGHTNING && entry.element()!=Element.EARTH && entry.element()!=Element.DARK && entry.element()!=Element.FIRE && entry.element()!=Element.WIND && entry.element()!=Element.WATER)continue;
            var d=new MagicStoneData();
            d.learn(entry.id());
            assertEquals(entry.tier()==3,ElementPassives.unlocked(d,entry.element()),entry.displayName());
            assertFalse(ElementPassives.unlocked(d,entry.element()==Element.EARTH?Element.LIGHTNING:Element.EARTH));
            for(var wand:Element.values())
                assertEquals(entry.tier()==3 && wand==entry.element(),ElementPassives.qualifies(d,entry.element(),wand));
            assertFalse(ElementPassives.qualifies(d,entry.element(),null));
            if(entry.tier()==3) {tested++;if(entry.element()==Element.FIRE)fire++;}
        }
        assertTrue(tested>=8);
        assertTrue(fire>0);
    }
    @Test void historySurvivesForgettingAndReload() {
        var d=new MagicStoneData();
        assertFalse(ElementPassives.unlocked(d,Element.EARTH));
        d.setProgress(Element.EARTH,SpellCatalog.Chain.EARTH_RING,3);
        assertFalse(ElementPassives.unlocked(d,Element.EARTH));
        var spell=net.minecraft.resources.ResourceLocation.parse("tnc:rock_kingdom");
        d.learn(spell);
        d.forget(spell);
        var loaded=new MagicStoneData();
        loaded.deserializeNBT(d.serializeNBT());
        assertTrue(ElementPassives.unlocked(loaded,Element.EARTH));
        assertFalse(ElementPassives.unlocked(loaded,Element.LIGHTNING));
    }
}
