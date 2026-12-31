package com.tnc.fieldfix;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Aggregate timings only. Never sample stacks or write on every frame. */
@Mod.EventBusSubscriber(modid="tnc_fieldfix",value=Dist.CLIENT)
public final class FrameSample {
    private static long last, start, worst;
    private static int frames, slow, frozen;
    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        if (event.phase!=TickEvent.Phase.START) return;
        var mc=Minecraft.getInstance();
        if (mc.level==null || mc.level.dimension()!=Level.OVERWORLD || mc.player==null ||
            mc.screen!=null || mc.isPaused() || !mc.isWindowActive()) {
            last=0;
            return;
        }
        long now=System.nanoTime();
        if(last==0){
            start=last=now;
            frames=slow=frozen=0;
            worst=0;
            return;
        }
        long delta=now-last;
        last=now;
        frames++;
        if(delta>=50_000_000L)slow++;
        if(delta>=250_000_000L)frozen++;
        worst=Math.max(worst,delta);
        if(now-start>=30_000_000_000L){
            com.mojang.logging.LogUtils.getLogger().info("[TN-C field] overworld fps={} frames>=50ms={} frames>=250ms={} maxMs={}",
                Math.round(frames*1e9/(now-start)),slow,frozen,worst/1_000_000L);
            last=0;
        }
    }
}
