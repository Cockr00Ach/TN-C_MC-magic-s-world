package com.tnc.tnc.client;

import com.tnc.tnc.boss.TNThunderNailEntity;
import com.tnc.tnc.boss.earth.TNEarthPillarEntity;
import com.tnc.tnc.boss.wind.WindShadowTrial;
import com.tnc.tnc.magic.TNOrbEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class TrialTargetHud {
    private record Target(String name, float health, float max, int color) {}

    private static Target target(Entity entity) {
        if (entity instanceof TNThunderNailEntity nail)
            return new Target("雷锲", nail.health(), nail.NAIL_HEALTH, 0xffcf99ff);
        if (entity instanceof TNEarthPillarEntity pillar)
            return new Target("岩柱", pillar.health(), pillar.PILLAR_HEALTH, 0xffedbc72);
        if (entity instanceof WindShadowTrial.Shadow shadow)
            return new Target("风影", shadow.health(), shadow.MAX_HEALTH, 0xff80eacc);
        if (entity instanceof com.tnc.tnc.boss.fire.VolcanicTortoiseEntity tortoise && tortoise.isWeakened())
            return new Target("火山巨龟 · 虚弱", tortoise.getHealth(), tortoise.getMaxHealth(), 0xffff985e);
        if (entity instanceof LivingEntity mob && (mob.getType() == TNOrbEntities.FIGHTING_ANGEL.get()
                || mob.getType() == TNOrbEntities.EVIL_GOD.get()))
            return new Target(mob.getDisplayName().getString(), mob.getHealth(), mob.getMaxHealth(),
                    mob.getType() == TNOrbEntities.EVIL_GOD.get() ? 0xffb78ee6 : 0xffffdf88);
        return null;
    }

    private static Entity selected;

    @SubscribeEvent
    public static void outline(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        selected = null;
        var camera = mc.getCameraEntity();
        if (camera == null || mc.level == null || mc.options.hideGui) return;
        float partial = event.getPartialTick();
        var eye = camera.getEyePosition(partial);
        var end = camera.pick(48, partial, false).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(camera, eye, end,
                camera.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                e -> e.isAlive() && e.isPickable() && !e.isSpectator(), eye.distanceToSqr(end));
        if (hit == null || target(hit.getEntity()) == null) return;
        selected = hit.getEntity();
        var cameraPos = event.getCamera().getPosition();
        var offset = selected.getPosition(partial).subtract(selected.position()).subtract(cameraPos);
        var buffers = mc.renderBuffers().bufferSource();
        var lines = net.minecraft.client.renderer.RenderType.lines();
        net.minecraft.client.renderer.LevelRenderer.renderLineBox(event.getPoseStack(), buffers.getBuffer(lines),
                selected.getBoundingBox().move(offset).inflate(.025), .92F, .83F, 1F, .8F);
        buffers.endBatch(lines);
    }

    @SubscribeEvent
    public static void draw(RenderGuiOverlayEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (selected == null || selected.level() != mc.level || !selected.isAlive() || mc.options.hideGui
                || !event.getOverlay().id().toString().equals("minecraft:crosshair")) return;
        var t = target(selected);
        if (t == null || t.health <= 0) return;
        var g = event.getGuiGraphics();
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 21;
        g.drawCenteredString(mc.font, t.name + "  " + (int)Math.ceil(t.health) + " / " + (int)Math.ceil(t.max), x, y, t.color);
        g.fill(x - 45, y + 11, x + 45, y + 16, 0xdd18151d);
        g.fill(x - 44, y + 12, x - 44 + Math.round(88 * Math.min(1, t.health / t.max)), y + 15, t.color);
    }
}
