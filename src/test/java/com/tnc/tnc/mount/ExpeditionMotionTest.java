package com.tnc.tnc.mount;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.mount.VoyageKind.*;
import static com.tnc.tnc.mount.VoyageMotion.*;

class ExpeditionMotionTest {
    @Test void packetDoesNotTruncateAirOrWingReserves() {
        for (var kind : values()) for (var clip : kind.clips) {
            for (var v : new int[]{0, 1, 160, 255, 256, 600, 2400, 3200}) {
                int state = pack(clip, v, 3, kind.cooldown, true);
                assertEquals(v, reserve(state));
                assertEquals(3, streak(state));
                assertEquals(kind.cooldown, cooldown(state));
                assertEquals(clip, pose(state));
                assertTrue(mode(state));
            }
        }
    }

    @Test void griffinNeedsRoomAndFourTicksThenConsumesWing() {
        var m = new ExpeditionMotion(GRIFFIN);
        for (int i = 0; i < 10; ++i) m.griffin(UP, true, true, true, false, 0);
        assertFalse(m.flying);
        for (int i = 0; i < 4; ++i) m.griffin(UP, true, true, true, true, 0);
        assertFalse(m.flying);
        m.griffin(UP, true, true, true, true, 0);
        assertTrue(m.flying);
        assertEquals(238, m.reserve);
        for (int i = 0; i < 119; ++i) m.griffin(UP, false, true, true, true, 0);
        assertEquals(0, m.reserve);
        m.griffin(UP, false, true, true, true, 0);
        assertTrue(m.vertical < 0);
        assertEquals(Pose.GLIDE, m.pose);
        m.griffin(0, true, true, true, true, 0);
        assertEquals(4, m.reserve);
    }

    @Test void arcHasExactEndpointsAndCannotResumeThroughAnObstacle() {
        var m = new ExpeditionMotion(GRIFFIN);
        for (int rise = -6; rise <= 6; ++rise) {
            assertEquals(0, ExpeditionMotion.arcHeight(rise, 0));
            assertEquals(rise, ExpeditionMotion.arcHeight(rise, 1));
        }
        assertTrue(ExpeditionMotion.arcHeight(4, .86) > 4);
        assertTrue(m.canPounce(ABILITY));
        m.pounce(ExpeditionMotion.arcTicks(8));
        assertEquals(210, m.reserve);
        assertEquals(40, m.cooldown);
        m.griffin(ABILITY, true, true, true, true, 0);
        assertEquals(Pose.POUNCE, m.pose);
        m.collision(true, false);
        assertFalse(m.onArc);
        m.clearPilot();
        assertFalse(m.canPounce(ABILITY));
        m.cooldown = 0;
        m.reserve = 29;
        assertFalse(m.canPounce(ABILITY));
    }

    private static ExpeditionMotion bird() {
        var m = new ExpeditionMotion(HUMMINGBIRD);
        m.flying = true;
        return m;
    }
    private static void fly(ExpeditionMotion m, int keys, int ticks) {
        for (int i=0; i<ticks; i++) m.bird(keys, false, true, true, true);
    }

    @Test void hoveringAndPrecisionBraking() {
        var m = bird();
        fly(m, FORWARD, 8);
        assertEquals(.45, m.speed, 1e-7);
        fly(m, 0, 5);
        assertEquals(0, m.speed, 1e-7);
        fly(m, ABILITY, 5);
        fly(m, 0, 1);
        assertTrue(m.precise);
        fly(m, LEFT | UP, 5);
        assertEquals(.15, Math.hypot(m.vertical,m.lateral), 1e-7);
        fly(m, 0, 2);
        assertEquals(0, Math.hypot(m.vertical,m.lateral), 1e-7);
        fly(m, 0, 100);
        assertEquals(Pose.HOVER,m.pose);
        assertEquals(0, m.speed);
    }

    @Test void dartDistanceIsFixedInThreeDimensionsAndReleaseDoesNotAddDrift() {
        for (int keys : new int[]{FORWARD, BACK, LEFT, RIGHT, UP, DOWN, FORWARD|LEFT|UP, BACK|RIGHT|DOWN}) {
            var m = bird();
            fly(m, keys | ABILITY, 5);
            double x = 0, y = 0, z = 0;
            for (int tick = 0; tick < 8; tick++) {
                fly(m, tick == 0 ? keys | ABILITY : 0, 1);
                assertEquals(Pose.DART, m.pose);
                x += m.lateral;
                y += m.vertical;
                z += m.speed;
            }
            assertEquals(7, Math.sqrt(x*x+y*y+z*z), 1e-6);
            fly(m, 0, 1);
            assertEquals(0, Math.abs(m.speed)+Math.abs(m.lateral)+Math.abs(m.vertical), 1e-6);
        }
    }

    @Test void dartTakesEightStepsAndCannotAutoRepeat() {
        var m = bird();
        int k = ABILITY | BACK | RIGHT;
        fly(m, k, 5);
        int initial = m.reserve;
        double d = 0;
        for (int i=0; i<8; i++) {
            fly(m, k, 1);
            d += Math.hypot(m.speed, m.lateral);
            assertEquals(Pose.DART,m.pose);
        }
        assertEquals(7, d, 1e-6);
        assertEquals(initial - 48, m.reserve);
        assertEquals(40,m.cooldown);
        m.cooldown = 0;
        fly(m,k,50);
        assertNotEquals(Pose.DART,m.pose);
        fly(m,0,1);
        assertFalse(m.precise);
        fly(m,k,6);
        m.collision(true,false);
        assertEquals(0,m.burst);
        assertEquals(0,m.lateral);
    }

    @Test void birdCannotPersistAFloatWithNoPilotOrEnergy() {
        var m = bird();
        fly(m,0,800);
        assertEquals(0,m.reserve);
        fly(m,UP,1);
        assertEquals(-.125,m.vertical);
        m.reserve = 500;
        m.bird(0,false,false,true,true);
        assertEquals(Pose.GLIDE,m.pose);
        m.bird(UP,false,true,false,true);
        assertTrue(m.vertical<0);
    }

    @Test void whaleHoldsDepthAndHasFiniteSharedAir() {
        var m = new ExpeditionMotion(WHALE);
        for (int i = 0; i < 5; i++) m.whale(DOWN,true,true,0,false,0);
        assertFalse(m.submerged);
        m.whale(DOWN,true,true,0,false,0);
        assertTrue(m.submerged);
        assertEquals(Pose.SOUND_DIVE,m.pose);
        for (int i = 0; i < 30; i++) m.whale(DOWN,true,false,4,false,0);
        assertEquals(-.30,m.vertical,1e-7);
        for (int i = 0; i < 3170; i++) m.whale(0,true,false,4,false,0);
        assertEquals(0,m.reserve);
        assertEquals(0,m.vertical,1e-7);
        m.whale(UP,true,false,4,false,0);
        assertTrue(m.vertical>0);
        for (int i = 0; i < 160; i++) m.whale(0,true,true,0,false,0);
        assertEquals(3200,m.reserve);
        assertFalse(m.submerged);
    }

    @Test void whaleSongNeedsWaterAndANewPress() {
        var m = new ExpeditionMotion(WHALE);
        m.whale(ABILITY,false,true,0,false,0);
        assertFalse(m.sounded);
        m.whale(0,true,false,1,false,0);
        m.whale(ABILITY,true,false,1,false,0);
        assertTrue(m.sounded);
        assertEquals(160,m.cooldown);
        m.cooldown = 0;
        m.whale(ABILITY,true,false,1,false,0);
        assertFalse(m.sounded);
        for (int i=0; i<40; i++) m.whale(FORWARD,true,false,0,true,0);
        assertEquals(.18,m.speed,1e-6);
    }

    @Test void crabNeedsWetContinuousSupportAndStopsAtCeiling() {
        var m = new ExpeditionMotion(CRAB);
        m.crab(ABILITY | UP,false,true,true,true,true);
        assertFalse(m.latched);
        m.crab(0,true,true,true,true,true);
        m.crab(ABILITY | UP,true,true,true,true,true);
        assertTrue(m.latched);
        assertEquals(.2,m.vertical);
        m.crab(UP | LEFT,true,false,true,false,false);
        assertEquals(0,m.vertical);
        assertEquals(0,m.lateral);
        m.crab(LEFT,true,false,true,true,false);
        assertEquals(-.4,m.lateral);
        m.crab(UP,true,false,false,true,true);
        assertFalse(m.latched);
        assertTrue(m.vertical<0);
        for (int i=0; i<210; i++) m.crab(UP,true,false,false,true,true);
        assertEquals(0,m.reserve);
        m.crab(0,true,true,false,false,false);
        assertEquals(2,m.reserve);
        m.crab(ABILITY,true,false,true,true,true);
        m.clearPilot();
        assertFalse(m.latched);
    }

    @Test void sixRigsHaveAllClipsAndCorrectSeats() throws Exception {
        var assets = Path.of("src/main/resources/assets/tnc");
        for (var kind : values()) {
            String id = kind.id;
            var geo = JsonParser.parseString(Files.readString(assets.resolve("geo/mount/"+id+".geo.json")))
                    .getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            var bones = new HashSet<String>();
            for (var part : geo.getAsJsonArray("bones")) {
                var bone = part.getAsJsonObject();
                String name = bone.get("name").getAsString();
                assertTrue(bones.add(name));
                if (name.equals("rider_anchor")) {
                    var pose = MountRiderPose.forSpecies(id);
                    var pivot = bone.getAsJsonArray("pivot");
                    assertEquals(pivot.get(1).getAsDouble()/16, pose.ridingOffset()+.35, 1e-5, id);
                    assertEquals(pivot.get(2).getAsDouble()/16, pose.rearOffset(), 1e-5, id);
                }
            }
            assertTrue(bones.contains("rider_anchor"),id);
            var animations = JsonParser.parseString(Files.readString(assets.resolve("animations/mount/"+id+".animation.json")))
                    .getAsJsonObject().getAsJsonObject("animations");
            for (var p : kind.clips) {
                String key = "animation."+id+"."+p.name().toLowerCase(Locale.ROOT);
                assertTrue(animations.has(key),key);
                assertTrue(bones.containsAll(animations.getAsJsonObject(key).getAsJsonObject("bones").keySet()),key);
            }
            assertTrue(Files.isRegularFile(assets.resolve("textures/entity/mount/"+id+".png")));
            assertTrue(Files.isRegularFile(assets.resolve("models/item/"+id+"_spawn_egg.json")));
            for (String lang : List.of("zh_cn","en_us")) {
                var text = JsonParser.parseString(Files.readString(assets.resolve("lang/"+lang+".json"))).getAsJsonObject();
                assertTrue(text.has("entity.tnc."+id) && text.has("item.tnc."+id+"_spawn_egg"));
            }
        }
    }
}
