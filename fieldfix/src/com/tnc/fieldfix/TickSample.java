package com.tnc.fieldfix;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc_fieldfix")
public final class TickSample {
    private static long since,start,worst;
    private static int ticks,slow;
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void begin(TickEvent.ServerTickEvent e) {
        if(e.phase==TickEvent.Phase.START)start=System.nanoTime();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void end(TickEvent.ServerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;
        if(e.getServer().overworld().players().isEmpty()){since=0;return;}
        if(since==0){since=start;worst=ticks=slow=0;}
        long now=System.nanoTime(),elapsed=now-start;
        ticks++;
        if(elapsed>=100_000_000L)slow++;
        worst=Math.max(worst,elapsed);
        if(now-since>=30_000_000_000L){
            com.mojang.logging.LogUtils.getLogger().info("[TN-C field] server ticks={} ticks>=100ms={} maxMs={}",ticks,slow,worst/1_000_000L);
            since=0;
        }
    }
}
