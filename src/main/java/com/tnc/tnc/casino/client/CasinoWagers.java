package com.tnc.tnc.casino.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.casino.machine.CasinoPackets;
import com.tnc.tnc.casino.machine.TNMachineEntity;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class CasinoWagers {
    private record Flight(ItemStack item, int target, double launch, double spread) {}
    private static final Map<TNMachineEntity, List<Flight>> flights = new WeakHashMap<>();

    public static void jump(CasinoPackets.PrizeJump message) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getBlockEntity(message.pos()) instanceof TNMachineEntity machine)) return;
        var list = flights.computeIfAbsent(machine, ignored -> new ArrayList<>());
        int count = message.stack().getCount();
        var single = message.stack().copyWithCount(1);
        for (int i = 0; i < count; i++) {
            list.add(new Flight(single, message.target(), level.getGameTime() + (double)i / count,
                    level.random.nextDouble() * 1.5 - .75));
        }
        if (level.getGameTime() % 4 == 0 || list.size() == count)
            level.playLocalSound(message.pos(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, .35F,
                    1.1F + level.random.nextFloat() * .55F, false);
    }

    static void render(TNMachineEntity machine, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var list = flights.get(machine);
        if (machine.stake() == 0 && list == null) return;
        var mc = Minecraft.getInstance();
        var level = machine.getLevel();
        var pos = machine.getBlockPos();
        var bounds = machine.getBlockState().getShape(level, pos).bounds();
        Vec3 start = new Vec3(bounds.getCenter().x, bounds.maxY + .43, bounds.getCenter().z);
        double now = level.getGameTime() + partial;
        if (machine.stake() > 0 && !machine.displayedItem().isEmpty()) {
            pose.pushPose();
            pose.translate(start.x, start.y + .055 * Math.sin(now * .15), start.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            item(mc, machine.displayedItem(), pose, buffers, light, .68F, 0);
            pose.translate(0, .52, 0);
            pose.scale(-.026F, -.026F, .026F);
            String label = "× " + machine.stake();
            if (!machine.spinning()) label += "  ·  " + Math.max(1, (int)Math.ceil((machine.startAt()-now)/20)) + " 秒";
            mc.font.drawInBatch(label, -mc.font.width(label)/2F, 0, 0xFFFFDB79, true, pose.last().pose(),
                    buffers, Font.DisplayMode.NORMAL, 0x9A1C1022, 15728880);
            pose.popPose();
        }
        if (list == null) return;
        for (var it = list.iterator(); it.hasNext();) {
            Flight flight = it.next();
            double t = (now - flight.launch()) / 14;
            var target = level.getEntity(flight.target());
            if (t >= 1 || target == null) { it.remove(); continue; }
            if (t < 0) continue;
            var end = target.getPosition(partial).subtract(Vec3.atLowerCornerOf(pos)).add(0, .9, 0);
            var side = end.subtract(start).cross(new Vec3(0,1,0)).normalize();
            double arc = 4 * t * (1 - t);
            var point = start.lerp(end, t).add(side.scale(flight.spread() * arc)).add(0, 1.15 * arc, 0);
            pose.pushPose();
            pose.translate(point.x, point.y, point.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            item(mc, flight.item(), pose, buffers, light, (float)(.44 * (1 - .65*t)), (float)(360*t));
            pose.popPose();
        }
        if (list.isEmpty()) flights.remove(machine);
    }

    private static void item(Minecraft mc, ItemStack stack, PoseStack pose, MultiBufferSource buffers,
                             int light, float size, float turn) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        pose.scale(size, size, size);
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, mc.level, 0);
        pose.popPose();
    }
}
