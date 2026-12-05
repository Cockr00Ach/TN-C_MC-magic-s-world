package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.WarriorLineMotifs;
import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
import com.tnc.tnc.warrior.WarriorChampionMotifs;
import com.tnc.tnc.warrior.WeaponChampionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** World-space contour figures follow the existing server-broadcast combo animation. */
@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class WarriorLineMotifRenderer {
    private record Cue(int entityId, WarriorAnimationClient.Active animation, Motif motif,
                       WarriorWeaponFamily family, String weapon, Vec3 origin, Vec3 forward, Vec3 side) {}
    private record Frame(Motif motif, Vec3 origin, Vec3 forward, Vec3 side,
                         double progress, double motion, double scale, float alpha) {}
    private static final Map<UUID, Cue> CUES = new LinkedHashMap<>();
    private static final RenderType BODY = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/beam_white.png"));
    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediateWithBuffers(
            Map.of(BODY, new BufferBuilder(393216)), new BufferBuilder(16384));
    private static ClientLevel world;
    private static final int MAX_CUES = 6;
    private static final int MAX_DRAWN = 4;

    private WarriorLineMotifRenderer() {}

    private static void syncWorld() {
        var level = Minecraft.getInstance().level;
        if (world != level) {
            CUES.clear();
            world = level;
        }
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        syncWorld();
        if (world == null) return;
        CUES.values().removeIf(cue -> !live(cue));
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var selected = new HashSet<UUID>();
        for (var player : world.players().stream()
                .sorted(Comparator.comparingDouble(player -> player.distanceToSqr(mc.player))).toList()) {
            var active = WarriorAnimationClient.active(player.getId());
            if (active == null || !player.isAlive() || player.isSpectator() || player.distanceToSqr(mc.player) > 48 * 48
                    || WarriorAnimationClient.clock() - active.startTick() >= active.durationTicks()
                    || WarriorChargeVisual.scale(player.getId(), 0) > 0) continue;
            var key = ForgeRegistries.ITEMS.getKey(player.getMainHandItem().getItem());
            if (key == null) continue;
            var family = WarriorWeapons.family(player.getMainHandItem());
            var motif = WarriorLineMotifs.select(key.toString(), family, active.animation(), active.hold());
            if (motif == null) continue;
            if (selected.size() >= MAX_CUES) break;
            selected.add(player.getUUID());
            var previous = CUES.get(player.getUUID());
            if (previous != null && previous.animation() == active) continue;
            Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 side = new Vec3(forward.z, 0, -forward.x);
            Vec3 origin = player.position();
            if (motif == Motif.DRAGON) {
                var ground = world.clip(new ClipContext(origin.add(0, .4, 0), origin.add(0, -3, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (ground.getType() == HitResult.Type.BLOCK) origin = ground.getLocation().add(0, .025, 0);
            }
            CUES.put(player.getUUID(), new Cue(player.getId(), active, motif, family, key.toString(),
                    origin, forward, side));
        }
        CUES.keySet().retainAll(selected);
    }

    private static boolean live(Cue cue) {
        var entity = world.getEntity(cue.entityId());
        if (entity == null || !entity.isAlive() || WarriorAnimationClient.active(cue.entityId()) != cue.animation()) return false;
        var key = ForgeRegistries.ITEMS.getKey(entity instanceof net.minecraft.world.entity.LivingEntity living
                ? living.getMainHandItem().getItem() : net.minecraft.world.item.Items.AIR);
        return key != null && cue.weapon().equals(key.toString())
                && WarriorAnimationClient.clock() - cue.animation().startTick() < cue.animation().durationTicks();
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        syncWorld();
        if (world == null) return;
        Vec3 camera = event.getCamera().getPosition();
        var mc = Minecraft.getInstance();
        VertexConsumer body = new WarriorEffectVertexConsumer(BUFFER.getBuffer(BODY));
        int drawn = 0;
        for (var source : CUES.values().stream().sorted(Comparator.comparingDouble(
                cue -> mc.player != null && cue.entityId() == mc.player.getId() ? -1 : cue.origin().distanceToSqr(camera))).toList()) {
            if (!live(source)) continue;
            var cue = attached(source, event.getPartialTick());
            double distance = cue.origin().distanceTo(camera);
            if (distance >= 48) continue;
            if (drawn >= MAX_DRAWN) break;
            double progress = (WarriorAnimationClient.clock() - cue.animation().startTick() + event.getPartialTick())
                    / cue.animation().durationTicks();
            float alpha = WarriorLineMotifs.opacity(progress) * (float) Math.min(1, (48 - distance) / 12);
            if (alpha <= 0) continue;
            drawn++;
            double motion = WarriorHeavyMotion.progress(cue.animation().animation(), cue.family(), false, (float) progress);
            var offset = WarriorLineMotifs.offset(cue.motif());
            Vec3 at = cue.origin().add(cue.forward().scale(offset.z)).add(cue.side().scale(offset.x)).add(0, offset.y, 0);
            double scale = cue.motif() == Motif.DRAGON ? .75 + .4 * WarriorLineMotifs.smooth(progress / .6) : 1;
            if (cue.motif() == Motif.CRANE) at = at.add(0, .45 * WarriorLineMotifs.smooth(progress), 0);
            draw(body, new Frame(cue.motif(), at, cue.forward(), cue.side(), progress, motion, scale, alpha), camera, distance);
        }
        var champions = new ArrayList<WeaponChampionEntity>();
        for (var entity : world.entitiesForRendering()) {
            if (entity instanceof WeaponChampionEntity boss && boss.isAlive() && boss.distanceToSqr(camera) < 48 * 48) {
                champions.add(boss);
            }
        }
        champions.sort(Comparator.comparingDouble(boss -> boss.distanceToSqr(camera)));
        double now = world.getGameTime() + event.getPartialTick();
        for (var boss : champions) {
            if (drawn >= MAX_DRAWN) break;
            var impact = boss.impactCue();
            boolean hit = WarriorChampionMotifs.visible(impact, now, boss.isAlive(), boss.weaponPose())
                    && WarriorChampionMotifs.select(boss.champion(), impact) != null;
            var cue = hit ? impact : boss.warning();
            if (!WarriorChampionMotifs.visible(cue, now, boss.isAlive(), boss.weaponPose())) continue;
            var motif = WarriorChampionMotifs.select(boss.champion(), cue);
            if (motif == null) continue;
            double distance = boss.position().distanceTo(camera);
            double progress = cue.progress(now);
            float alpha = WarriorChampionMotifs.opacity(progress, hit) * (float) Math.min(1, (48 - distance) / 12);
            if (alpha <= 0) continue;
            // Bows lock their target tile in cue.origin(). The spirit belongs behind the archer.
            var forward = cue.forward().multiply(1, 0, 1).normalize();
            var side = new Vec3(forward.z, 0, -forward.x);
            var at = boss.getPosition(event.getPartialTick()).add(forward.scale(-1.35))
                    .add(0, motif == Motif.FALCON ? .8 : .25, 0);
            double scale = Math.min(1.2, .75 + boss.getBbHeight() * .12);
            draw(body, new Frame(motif, at, forward, side, hit ? 1 : progress,
                    WarriorChampionMotifs.motion(progress, hit), scale, alpha), camera, distance);
            drawn++;
        }
        BUFFER.endBatch(BODY);
    }

    private static void draw(VertexConsumer body, Frame frame, Vec3 camera, double distance) {
        var model = WarriorLineMotifs.model(frame.motif());
        int stride = distance > 24 ? 2 : 1;
        double reveal = WarriorLineMotifs.reveal(frame.progress());
        for (var plate : model.plates()) {
            var points = plate.points();
            Vec3 a = transform(frame, plate.group(), points.get(0), camera);
            Vec3 b = transform(frame, plate.group(), points.get(1), camera);
            Vec3 c = transform(frame, plate.group(), points.get(2), camera);
            Vec3 d = points.size() == 3 ? c : transform(frame, plate.group(), points.get(3), camera);
            Vec3 normal = b.subtract(a).cross(c.subtract(a)).normalize();
            float shade = (float) (.78 + .22 * Math.abs(normal.x * .48 + normal.y * .80 - normal.z * .34));
            float alpha = plate.opacity() * frame.alpha() * (float) reveal;
            // Only one facing is submitted, so thin feather and cloth panels never blend twice.
            if (normal.dot(a) > 0) quad(body, d, c, b, a, plate.color(), alpha, shade);
            else quad(body, a, b, c, d, plate.color(), alpha, shade);
        }
        for (var stroke : model.strokes()) {
            double revealed = reveal * (stroke.points().size() - 1);
            // Keep incised lines dark. Only the broad, light-coloured accents get an emissive core.
            int color = stroke.color();
            boolean lit = stroke.width() >= .020 && ((color >> 16 & 255) + (color >> 8 & 255) + (color & 255)) >= 490;
            int coreRed = (color >> 16 & 255) * 4 / 5 + 51;
            int coreGreen = (color >> 8 & 255) * 4 / 5 + 51;
            int coreBlue = (color & 255) * 4 / 5 + 51;
            int coreColor = coreRed << 16 | coreGreen << 8 | coreBlue;
            for (int i = 0; i < stroke.points().size() - 1 && i < revealed; i += stride) {
                int end = Math.min(i + stride, stroke.points().size() - 1);
                Vec3 a = stroke.points().get(i), b = stroke.points().get(end);
                if (end > revealed) b = a.lerp(b, Math.max(0, (revealed - i) / (end - i)));
                Vec3 near = transform(frame, stroke.group(), a, camera);
                Vec3 far = transform(frame, stroke.group(), b, camera);
                tube(body, near, far, stroke.width() * frame.scale(), stroke.color(), frame.alpha() * .82f);
                // Share the pigment's depth sorting so a rear accent cannot shine through a front panel.
                if (lit) tube(body, near, far, stroke.width() * frame.scale() * .24, coreColor, frame.alpha() * .65f);
            }
        }
    }

    private static Cue attached(Cue cue, float partial) {
        if (cue.motif() == Motif.DRAGON) return cue;
        var entity = world.getEntity(cue.entityId());
        if (entity == null) return cue;
        float yaw = net.minecraft.util.Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
        var forward = Vec3.directionFromRotation(0, yaw);
        return new Cue(cue.entityId(), cue.animation(), cue.motif(), cue.family(), cue.weapon(),
                entity.getPosition(partial), forward, new Vec3(forward.z, 0, -forward.x));
    }

    private static Vec3 transform(Frame frame, int group, Vec3 point, Vec3 camera) {
        var local = WarriorLineMotifs.pose(frame.motif(), group, point, frame.motion()).scale(frame.scale());
        return frame.origin().subtract(camera).add(frame.side().scale(local.x)).add(0, local.y, 0).add(frame.forward().scale(local.z));
    }

    private static void tube(VertexConsumer out, Vec3 a, Vec3 b, double radius, int color, float alpha) {
        var direction = b.subtract(a);
        if (direction.lengthSqr() < 1e-10) return;
        var axis = Math.abs(direction.normalize().y) > .93 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        var u = direction.cross(axis).normalize().scale(radius);
        var v = direction.normalize().cross(u).normalize().scale(radius);
        Vec3 a0 = a.add(u), a1 = a.add(v), a2 = a.subtract(u), a3 = a.subtract(v);
        Vec3 b0 = b.add(u), b1 = b.add(v), b2 = b.subtract(u), b3 = b.subtract(v);
        quad(out, a0, b0, b1, a1, color, alpha, 1);
        quad(out, a1, b1, b2, a2, color, alpha, .8f);
        quad(out, a2, b2, b3, a3, color, alpha, .5f);
        quad(out, a3, b3, b0, a0, color, alpha, .68f);
        quad(out, a3, a2, a1, a0, color, alpha, .82f);
        quad(out, b0, b1, b2, b3, color, alpha, .92f);
    }

    private static void quad(VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha, float shade) {
        vertex(out, a, color, alpha, shade);
        vertex(out, b, color, alpha, shade);
        vertex(out, c, color, alpha, shade);
        vertex(out, d, color, alpha, shade);
    }

    private static void vertex(VertexConsumer out, Vec3 at, int color, float alpha, float shade) {
        out.vertex(at.x, at.y, at.z)
                .color(((color >> 16) & 255) / 255f * shade, ((color >> 8) & 255) / 255f * shade,
                        (color & 255) / 255f * shade, alpha).endVertex();
    }
}
