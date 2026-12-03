package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.WarriorLineMotifs;
import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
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
    private static final Map<UUID, Cue> CUES = new LinkedHashMap<>();
    private static final RenderType BODY = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/beam_white.png"));
    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediateWithBuffers(
            Map.of(BODY, new BufferBuilder(262144),
                    WarriorUltimateRadianceRenderType.TYPE, new BufferBuilder(131072)), new BufferBuilder(16384));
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
        if (world == null || CUES.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        var mc = Minecraft.getInstance();
        VertexConsumer body = new WarriorEffectVertexConsumer(BUFFER.getBuffer(BODY));
        VertexConsumer glow = WarriorUltimateRadianceRenderType.buffer(BUFFER);
        int drawn = 0;
        for (var source : CUES.values().stream().sorted(Comparator.comparingDouble(
                cue -> mc.player != null && cue.entityId() == mc.player.getId() ? -1 : cue.origin().distanceToSqr(camera))).toList()) {
            if (!live(source)) continue;
            var cue = attached(source, event.getPartialTick());
            double distance = cue.origin().distanceTo(camera);
            if (distance >= 48) continue;
            if (drawn++ >= MAX_DRAWN) break;
            double progress = (WarriorAnimationClient.clock() - cue.animation().startTick() + event.getPartialTick())
                    / cue.animation().durationTicks();
            float alpha = WarriorLineMotifs.opacity(progress) * (float) Math.min(1, (48 - distance) / 12);
            if (alpha <= 0) continue;
            double motion = WarriorHeavyMotion.progress(cue.animation().animation(), cue.family(), false, (float) progress);
            var offset = WarriorLineMotifs.offset(cue.motif());
            Vec3 at = cue.origin().add(cue.forward().scale(offset.z)).add(cue.side().scale(offset.x));
            double scale = cue.motif() == Motif.DRAGON ? .75 + .4 * WarriorLineMotifs.smooth(progress / .6) : 1;
            if (cue.motif() == Motif.CRANE) at = at.add(0, .45 * WarriorLineMotifs.smooth(progress), 0);
            var model = WarriorLineMotifs.model(cue.motif());
            int stride = distance > 24 ? 2 : 1;
            for (var stroke : model.strokes()) {
                double revealed = WarriorLineMotifs.reveal(progress) * (stroke.points().size() - 1);
                for (int i = 0; i < stroke.points().size() - 1 && i < revealed; i += stride) {
                    int end = Math.min(i + stride, stroke.points().size() - 1);
                    Vec3 a = stroke.points().get(i), b = stroke.points().get(end);
                    if (end > revealed) b = a.lerp(b, Math.max(0, (revealed - i) / (end - i)));
                    Vec3 near = transform(cue, stroke.group(), a, motion, at, camera, scale);
                    Vec3 far = transform(cue, stroke.group(), b, motion, at, camera, scale);
                    tube(body, near, far, stroke.width() * scale, stroke.color(), alpha * .82f);
                    if (stroke.width() >= .02) tube(glow, near, far, stroke.width() * scale * .28, 0xffedc6, alpha * .35f);
                }
            }
        }
        BUFFER.endBatch(BODY);
        BUFFER.endBatch(WarriorUltimateRadianceRenderType.TYPE);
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

    private static Vec3 transform(Cue cue, int group, Vec3 point, double progress, Vec3 origin, Vec3 camera, double scale) {
        var local = WarriorLineMotifs.pose(cue.motif(), group, point, progress).scale(scale);
        return origin.subtract(camera).add(cue.side().scale(local.x)).add(0, local.y, 0).add(cue.forward().scale(local.z));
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
