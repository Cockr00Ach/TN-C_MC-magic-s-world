package com.tnc.tnc.warrior;

import com.google.gson.Gson;
import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorLineMotifsTest {
    @Test void actualPrimaryCombosSelectTheThreeFigures() {
        assertPrimary("tnc:crescent_guandao", WarriorWeaponFamily.GREATSWORD, Motif.GUAN_YU);
        assertPrimary("tnc:red_tassel_spear", WarriorWeaponFamily.SPEAR, Motif.DRAGON);
        assertPrimary("tnc:han_iron_jian", WarriorWeaponFamily.LONGSWORD, Motif.CRANE);
        assertPrimary("tnc:earthshaker_hammer", WarriorWeaponFamily.HAMMER, Motif.TORTOISE);
        assertPrimary("tnc:storm_bow", WarriorWeaponFamily.BOW, Motif.FALCON);
        assertPrimary("tnc:doom_scythe", WarriorWeaponFamily.GREATSWORD, Motif.MANTIS);
        assertPrimary("tnc:eclipse_scythe", WarriorWeaponFamily.GREATSWORD, Motif.MANTIS);
        assertNull(WarriorLineMotifs.select(null, null, null, false));
        for (var family : WarriorWeaponFamily.values()) {
            assertNull(WarriorLineMotifs.select("minecraft:iron_axe", family, WarriorAnimation.SLASH_HORIZONTAL, false));
            assertNull(WarriorLineMotifs.select("tnc:crescent_guandao", family, WarriorAnimation.GS_SMASH, true));
        }
        assertNull(WarriorLineMotifs.select("tnc:dragon_sword", WarriorWeaponFamily.LONGSWORD,
                WarriorAnimation.SWORD_BREAKER, false));
    }

    private static void assertPrimary(String item, WarriorWeaponFamily family, Motif motif) {
        var skill = WarriorPerformance.forId(WarriorCombos.bySlot(family, 0), item);
        assertEquals(WarriorMove.parse("zzz"), skill.sequence());
        assertEquals(motif, WarriorLineMotifs.select(item, family, skill.animation(), false));
    }

    @Test void contoursAreFiniteSpatialAndStayWithinTheRenderBudget() {
        for (var motif : Motif.values()) {
            var model = WarriorLineMotifs.model(motif);
            assertSame(model, WarriorLineMotifs.model(motif));
            assertTrue(model.strokes().size() >= 25 && model.strokes().size() <= 120);
            int segments = 0;
            double depthMin = Double.POSITIVE_INFINITY, depthMax = Double.NEGATIVE_INFINITY;
            for (var stroke : model.strokes()) {
                assertTrue(stroke.width() >= .008 && stroke.width() <= .05);
                assertTrue(stroke.points().size() >= 2);
                segments += stroke.points().size() - 1;
                for (var point : stroke.points()) {
                    depthMin = Math.min(depthMin, point.z);
                    depthMax = Math.max(depthMax, point.z);
                    for (double progress : new double[]{0, .2, .5, .8, 1}) {
                        var moved = WarriorLineMotifs.pose(motif, stroke.group(), point, progress);
                        assertTrue(Double.isFinite(moved.x) && Double.isFinite(moved.y) && Double.isFinite(moved.z));
                        assertTrue(moved.length() < 6, motif.name());
                    }
                }
            }
            assertTrue(depthMax - depthMin > .4, motif + " must have actual depth");
            assertTrue(segments >= 150 && segments <= 1200, motif + " segments " + segments);
        }
    }

    @Test void guanYuStaysBehindWhileTheAnimatedPartsMoveAndFade() {
        assertTrue(WarriorLineMotifs.offset(Motif.GUAN_YU).z < -1);
        assertEquals(0, WarriorLineMotifs.offset(Motif.DRAGON).y);
        var point = new Vec3(.7, 3, .1);
        assertEquals(point, WarriorLineMotifs.pose(Motif.GUAN_YU, 0, point, .5));
        assertNotEquals(WarriorLineMotifs.pose(Motif.GUAN_YU, 1, point, 0),
                WarriorLineMotifs.pose(Motif.GUAN_YU, 1, point, .8));
        assertNotEquals(WarriorLineMotifs.pose(Motif.CRANE, 1, point, 0),
                WarriorLineMotifs.pose(Motif.CRANE, 1, point, .5));
        assertEquals(0, WarriorLineMotifs.opacity(0));
        assertEquals(0, WarriorLineMotifs.opacity(1));
        assertEquals(0, WarriorLineMotifs.opacity(2));
        assertEquals(1, WarriorLineMotifs.opacity(.5));
        assertEquals(1, WarriorLineMotifs.reveal(.5));
    }

    @Test void exportTheProductionContoursForOfflineVisualReview() throws Exception {
        var models = new LinkedHashMap<String, WarriorLineMotifs.Model>();
        for (var motif : Motif.values()) models.put(motif.name(), WarriorLineMotifs.model(motif));
        var output = Path.of("build/reports/warrior-line-motifs.json");
        Files.createDirectories(output.getParent());
        Files.writeString(output, new Gson().toJson(models));
    }

    @Test void translucentContoursAndGlowUseSeparateVertexBatches() throws Exception {
        var type = new org.objectweb.asm.tree.ClassNode();
        try (var input = getClass().getResourceAsStream("/com/tnc/tnc/warrior/client/WarriorLineMotifRenderer.class")) {
            assertNotNull(input);
            new org.objectweb.asm.ClassReader(input).accept(type, org.objectweb.asm.ClassReader.SKIP_DEBUG);
        }
        var initializer = type.methods.stream().filter(method -> method.name.equals("<clinit>")).findFirst().orElseThrow();
        boolean separateBuffers = false, entityShader = false;
        for (var instruction : initializer.instructions) {
            if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode call) {
                if (call.owner.equals("net/minecraft/client/renderer/MultiBufferSource")) {
                    assertNotEquals("immediate", call.name, "Switching one builder aliases the main contour consumer to the glow batch");
                    separateBuffers |= call.name.equals("immediateWithBuffers");
                }
                entityShader |= call.owner.equals("net/minecraft/client/renderer/RenderType")
                        && call.name.equals("entityTranslucentEmissive");
            }
        }
        assertTrue(separateBuffers);
        assertTrue(entityShader, "Spatial strokes use the standard textured entity shader path");
    }
}
