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
    @Test void actualPrimaryCombosSelectTheirWeaponFigures() {
        assertPrimary("tnc:crescent_guandao", WarriorWeaponFamily.GREATSWORD, Motif.GUAN_YU);
        assertPrimary("tnc:red_tassel_spear", WarriorWeaponFamily.SPEAR, Motif.CRANE);
        assertPrimary("tnc:bronze_spear", WarriorWeaponFamily.SPEAR, Motif.DRAGON);
        assertPrimary("tnc:sky_halberd", WarriorWeaponFamily.SPEAR, Motif.DRAGON);
        assertPrimary("tnc:bronze_halberd", WarriorWeaponFamily.LONGSWORD, Motif.DRAGON);
        assertPrimary("tnc:greatsword", WarriorWeaponFamily.GREATSWORD, Motif.DRAGON);
        assertPrimary("tnc:dragon_sword", WarriorWeaponFamily.LONGSWORD, Motif.DRAGON);
        assertPrimary("tnc:han_iron_jian", WarriorWeaponFamily.LONGSWORD, Motif.CRANE);
        assertPrimary("tnc:earthshaker_hammer", WarriorWeaponFamily.HAMMER, Motif.TORTOISE);
        assertPrimary("tnc:storm_bow", WarriorWeaponFamily.BOW, Motif.FALCON);
        assertPrimary("tnc:crimson_warblade", WarriorWeaponFamily.GREATSWORD, Motif.TIGER);
        assertPrimary("tnc:cloudridge_jian", WarriorWeaponFamily.LONGSWORD, Motif.FOX);
        assertPrimary("tnc:ember_bow", WarriorWeaponFamily.BOW, Motif.PHOENIX);
        assertPrimary("tnc:willow_leaf_dao", WarriorWeaponFamily.LONGSWORD, Motif.LUNA);
        assertPrimary("tnc:moon_bow", WarriorWeaponFamily.BOW, Motif.STAG);
        assertPrimary("tnc:doom_scythe", WarriorWeaponFamily.GREATSWORD, Motif.MANTIS);
        assertPrimary("tnc:eclipse_scythe", WarriorWeaponFamily.GREATSWORD, Motif.MANTIS);
        assertNull(WarriorLineMotifs.select(null, null, null, false));
        for (var family : WarriorWeaponFamily.values()) {
            assertNull(WarriorLineMotifs.select("minecraft:iron_axe", family, WarriorAnimation.SLASH_HORIZONTAL, false));
            assertNull(WarriorLineMotifs.select("tnc:crescent_guandao", family, WarriorAnimation.GS_SMASH, true));
        }
    }

    @Test void everyPlayerOffensiveComboMatchesTheCorrespondingMaster() {
        for (var entry : WarriorWeaponRanks.catalogue()) {
            var family = switch (entry.branch()) {
                case HALBERD -> WarriorWeaponFamily.SPEAR;
                case SCYTHE -> WarriorWeaponFamily.GREATSWORD;
                default -> WarriorWeaponFamily.valueOf(entry.branch().name());
            };
            String weapon = "tnc:" + entry.id();
            for (var base : WarriorCombos.forFamily(family)) {
                var skill = WarriorPerformance.forId(base, weapon);
                var player = WarriorLineMotifs.select(weapon, family, skill.animation(), false);
                String label = weapon + " " + skill.sequence();
                if (skill.slot() == 1) {
                    assertNull(player, label + " is a defensive hold");
                    continue;
                }
                var cue = new WeaponChampionCue(WeaponChampion.Strike.COMBO_FINISH, Vec3.ZERO, Vec3.ZERO,
                        new Vec3(0, 0, 1), 0, skill.animation().durationTicks(), 1, 1, 360, skill.animation());
                var master = WarriorChampionMotifs.select(entry.branch(), entry.id(), cue);
                assertNotNull(player, label);
                assertEquals(master, player, label);
                assertNull(WarriorLineMotifs.select(weapon, family, skill.animation(), true), label + " is still being held");
            }
        }
    }

    @Test void onlyAcceptedFinishersAndTheSuccessfulCounterHaveFigures() {
        for (var family : WarriorWeaponFamily.values()) {
            assertNotNull(WarriorLineMotifs.select("minecraft:iron_sword", family, WarriorAnimation.SPIN_SLASH, false));
            for (var excluded : new WarriorAnimation[]{WarriorAnimation.SLASH_LEFT, WarriorAnimation.SLASH_RIGHT,
                    WarriorAnimation.SLASH_HORIZONTAL, WarriorAnimation.BOW_CHARGE, WarriorAnimation.SWORD_CHARGE,
                    WarriorAnimation.GS_CHARGE, WarriorAnimation.HM_CHARGE, WarriorAnimation.SPEAR_CHARGE,
                    WarriorAnimation.ULTIMATE}) {
                assertNull(WarriorLineMotifs.select("tnc:hammer", family, excluded, false), family + " " + excluded);
            }
        }
        assertNull(WarriorLineMotifs.select("tnc:hammer", WarriorWeaponFamily.HAMMER, WarriorAnimation.BOW_AIM, false));
    }

    @Test void visibleWorldFiguresAreInFrontAndGuanYuKeepsHisRearPosition() {
        for (var motif : Motif.values()) {
            var at = WarriorLineMotifs.offset(motif);
            if (motif == Motif.GUAN_YU) assertTrue(at.z < -1);
            else assertTrue(at.z >= 1.5, motif + " should not be buried underneath the first-person camera");
        }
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

    @Test void pigmentFacetsHaveAreaAndFollowTheSameJointsAsTheirContours() {
        for (var motif : Motif.values()) {
            var model = WarriorLineMotifs.model(motif);
            assertFalse(model.plates().isEmpty(), motif.name());
            assertTrue(model.plates().size() <= 600, motif.name());
            var groups = model.strokes().stream().map(WarriorLineMotifs.Stroke::group)
                    .collect(java.util.stream.Collectors.toSet());
            for (var plate : model.plates()) {
                assertTrue(groups.contains(plate.group()), motif.name());
                assertTrue(plate.opacity() > 0 && plate.opacity() <= 1);
                var vertices = plate.points();
                assertTrue(vertices.size() == 3 || vertices.size() == 4);
                var a = vertices.get(0);
                for (int i = 2; i < vertices.size(); i++) {
                    double areaSquared = vertices.get(i - 1).subtract(a).cross(vertices.get(i).subtract(a)).lengthSqr();
                    assertTrue(areaSquared > 1e-14, () -> motif + " collapsed facet " + vertices);
                }
                for (var point : vertices) {
                    assertTrue(WarriorLineMotifs.pose(motif, plate.group(), point, .6).length() < 6, motif.name());
                }
            }
        }
    }

    @Test void exportTheProductionContoursForOfflineVisualReview() throws Exception {
        var models = new LinkedHashMap<String, WarriorLineMotifs.Model>();
        for (var motif : Motif.values()) models.put(motif.name(), WarriorLineMotifs.model(motif));
        var output = Path.of("build/reports/warrior-line-motifs.json");
        Files.createDirectories(output.getParent());
        Files.writeString(output, new Gson().toJson(models));
    }

    @Test void pigmentAndBrightContoursShareASortedEntityBatch() throws Exception {
        var type = new org.objectweb.asm.tree.ClassNode();
        try (var input = getClass().getResourceAsStream("/com/tnc/tnc/warrior/client/WarriorLineMotifRenderer.class")) {
            assertNotNull(input);
            new org.objectweb.asm.ClassReader(input).accept(type, org.objectweb.asm.ClassReader.SKIP_DEBUG);
        }
        var initializer = type.methods.stream().filter(method -> method.name.equals("<clinit>")).findFirst().orElseThrow();
        boolean fixedBuffer = false, entityShader = false;
        for (var instruction : initializer.instructions) {
            if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode call) {
                if (call.owner.equals("net/minecraft/client/renderer/MultiBufferSource")) {
                    fixedBuffer |= call.name.equals("immediateWithBuffers");
                }
                entityShader |= call.owner.equals("net/minecraft/client/renderer/RenderType")
                        && call.name.equals("entityTranslucentEmissive");
            }
        }
        assertTrue(fixedBuffer);
        assertTrue(entityShader, "Spatial strokes use the standard textured entity shader path");
        var render = type.methods.stream().filter(method -> method.name.equals("render")).findFirst().orElseThrow();
        int consumers = 0;
        for (var instruction : render.instructions) {
            if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode call) {
                assertFalse(call.owner.endsWith("WarriorUltimateRadianceRenderType"),
                        "A separate additive pass draws rear contours through the front pigment");
                if (call.name.equals("getBuffer")) consumers++;
            }
        }
        assertEquals(1, consumers, "Pigment and bright cores must enter one sorted translucent batch");
    }

    @Test
    void everyAnimalMovesItsBodyAndJointsContinuouslyThroughContact() {
        for (var motif : Motif.values()) {
            if (motif == Motif.GUAN_YU) continue;
            var moving = new java.util.HashSet<Integer>();
            var groups = new java.util.HashSet<Integer>();
            for (var plate : WarriorLineMotifs.model(motif).plates()) {
                int group = plate.group();
                groups.add(group);
                for (var p : plate.points()) {
                    var ready = WarriorLineMotifs.pose(motif, group, p, .32);
                    var hit = WarriorLineMotifs.pose(motif, group, p, .58);
                    if (ready.distanceTo(hit) > .15) moving.add(group);
                    assertTrue(hit.distanceTo(WarriorLineMotifs.pose(motif, group, p, .5801)) < .01);
                }
            }
            assertEquals(groups, moving, motif.name());
        }
    }
}
