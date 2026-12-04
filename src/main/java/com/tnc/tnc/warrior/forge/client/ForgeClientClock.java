package com.tnc.tnc.warrior.forge.client;

import com.tnc.tnc.warrior.forge.ForgeSession;
import com.tnc.tnc.warrior.forge.WarriorForgeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.WeakHashMap;

/** Smooth the four-tick station sync, keeping remote work tied to its owner's packets. */
final class ForgeClientClock {
    private record Sample(int tick, long received) {}
    private static final WeakHashMap<WarriorForgeEntity, Sample> SAMPLES = new WeakHashMap<>();

    static float offset(WarriorForgeEntity be, float partial) {
        if (be.session == null || be.getLevel() == null) return 0;
        long now = be.getLevel().getGameTime();
        var old = SAMPLES.get(be);
        if (old == null || old.tick() != be.session.activeTicks) {
            old = new Sample(be.session.activeTicks, now);
            SAMPLES.put(be, old);
        }
        int interval = be.session.handForged && be.session.stage == ForgeSession.Stage.HEATING ? ForgeSession.FIRE_SYNC_TICKS : 4;
        return Math.max(0, Math.min(interval, now - old.received() + partial));
    }

    static int held(WarriorForgeEntity be) {
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getUUID().equals(be.owner)) {
            // As soon as the local player lets go, stop showing the previous server hold.
            if (mc.player.isUsingItem() && (mc.player.getUseItem().getItem() instanceof com.tnc.tnc.warrior.forge.ForgeHammerItem)
                    && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                    && hit.getBlockPos().equals(be.getBlockPos())) return mc.player.getTicksUsingItem();
            return 0;
        }
        return be.holding ? be.holdTicks : 0;
    }

    static float cursor(WarriorForgeEntity be, float partial) {
        var s = be.session;
        if (s == null || s.strokes == 0) return .5f;
        return (s.rhythmCursor(0) + offset(be, partial) / 56f) % 1;
    }

    static boolean ready(WarriorForgeEntity be, float partial) {
        return be.session != null && Math.abs(cursor(be, partial) * 56 - 28) <= be.session.rhythmToleranceTicks();
    }
}
