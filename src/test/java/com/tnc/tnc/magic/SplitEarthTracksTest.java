package com.tnc.tnc.magic;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static com.tnc.tnc.magic.SpellCatalog.Chain.*;
import static org.junit.jupiter.api.Assertions.*;

class SplitEarthTracksTest {
    private static ResourceLocation id(String name){ return ResourceLocation.fromNamespaceAndPath("tnc",name); }

    @Test void oldBindingsAndPointsSurviveBothFormats() {
        for (boolean merged : new boolean[]{false,true}) {
            var data = new MagicStoneData();
            for (String name : new String[]{"earth_shot","earth_stir","earth_spike","rock_burst","earth_god_spear"})
                data.learn(id(name));
            if(merged)data.setProgress(Element.EARTH,EARTH_SHOT,5);
            var saved = data.serializeNBT();
            saved.remove("SplitEarthTracks");
            saved.putBoolean("EarthSequence10",merged);
            saved.putInt("PointsSpent",19);
            var copy = new MagicStoneData();
            copy.deserializeNBT(saved);
            copy.deserializeNBT(copy.serializeNBT());
            assertEquals(data.getLearned(),copy.getLearned());
            for(int i=0;i<MagicStoneData.LOADOUT_SLOTS;i++)assertEquals(data.getSlot(i),copy.getSlot(i));
            assertEquals(19,copy.getPointsSpent());
            assertEquals(1,copy.getProgress(Element.EARTH,EARTH_SHOT));
            assertEquals(3,copy.getProgress(Element.EARTH,EARTH_MOVE));
            assertFalse(copy.hasLearned(id("earth_ball")));
        }
    }
}
