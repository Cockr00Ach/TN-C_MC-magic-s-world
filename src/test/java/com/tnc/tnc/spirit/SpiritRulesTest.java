package com.tnc.tnc.spirit;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tnc.tnc.magic.Element;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpiritRulesTest {
    @Test void fractionsAreNotLostOrRoundedUp() {
        for (int n = 0; n <= 7; n++) {
            int carry = 0;
            long total = 0;
            for (int i = 0; i < 100; i++) {
                long value = SpiritRules.bonus(1,n,carry);
                carry = (int)(value % 100);
                total += value / 100;
            }
            assertEquals(3L * n,total);
            assertEquals(0,carry);
        }
    }

    @Test void seasonalSunAngleSetsTheBoundary() {
        assertTrue(SpiritRules.daylight(0));
        assertTrue(SpiritRules.daylight(.249f));
        assertFalse(SpiritRules.daylight(.25f));
        assertFalse(SpiritRules.daylight(.50f));
        assertFalse(SpiritRules.daylight(.749f));
        assertTrue(SpiritRules.daylight(.75f));
    }

    private JsonObject json(String name) throws Exception {
        try (var in = getClass().getResourceAsStream("/assets/tnc/"+name+".json")) {
            assertNotNull(in,name);
            return JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void allSevenNonHumanoidRigsAndCrystalsResolve() throws Exception {
        assertEquals(7,Element.values().length);
        var lang = json("lang/zh_cn");
        for (Element e : Element.values()) {
            String name = e.id()+"_spirit";
            assertTrue(lang.has("entity.tnc.natural_"+name));
            assertTrue(lang.has("item.tnc."+name+"_crystal"));
            var geo = json("geo/entity/"+name+".geo").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            var bones = new HashSet<String>();
            for (var node : geo.getAsJsonArray("bones")) {
                var bone = node.getAsJsonObject();
                assertTrue(bones.add(bone.get("name").getAsString()));
                if (bone.has("parent")) assertTrue(bones.contains(bone.get("parent").getAsString()));
            }
            assertFalse(bones.contains("head"));
            var clips = json("animations/entity/"+name+".animation").getAsJsonObject("animations");
            for (var action : Set.of("idle","greet","offer")) {
                var clip = clips.getAsJsonObject("animation."+name+"."+action);
                assertNotNull(clip);
                assertTrue(bones.containsAll(clip.getAsJsonObject("bones").keySet()));
                assertEquals(action.equals("idle"),clip.get("loop").getAsBoolean());
            }
            for (String file : new String[]{"entity/"+name,"entity/"+name+"_glowmask","item/"+name+"_crystal"})
                assertNotNull(getClass().getResource("/assets/tnc/textures/"+file+".png"),file);
            var model = json("models/item/"+name+"_crystal");
            assertEquals("tnc:item/"+name+"_crystal",model.getAsJsonObject("textures").get("0").getAsString());
            assertTrue(model.getAsJsonArray("elements").size() >= 56);
        }
    }
}
