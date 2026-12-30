package com.tnc.tnc.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.ref.Reference;

/** Releases client-only world references; InkShaderClient exclusively owns shader transitions. */
@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class ClientWorldLifecycleGuard {
    private static ClientLevel lastLevel;
    private static final java.util.List<java.lang.management.GarbageCollectorMXBean> COLLECTORS =
            java.lang.management.ManagementFactory.getGarbageCollectorMXBeans();
    private static long sampledAt, gcMillis, nextLog;

    private static void sample(Minecraft mc) {
        long now=System.nanoTime();
        if (mc.level==null || mc.isPaused() || mc.getOverlay()!=null || !mc.isWindowActive()) {
            sampledAt=0;
            return;
        }
        long gap=now-sampledAt;
        if (sampledAt!=0 && gap<200_000_000L) return;
        long total=0;
        for(var gc:COLLECTORS) total+=Math.max(0,gc.getCollectionTime());
        if (sampledAt!=0 && gap>=600_000_000L && now>=nextLog) {
            Runtime runtime=Runtime.getRuntime();
            com.mojang.logging.LogUtils.getLogger().warn(
                "[TN-C stall] dimension={} sampleGap={}ms gcDelta={}ms heap={}MiB max={}MiB",
                mc.level.dimension().location(),gap/1_000_000L,total-gcMillis,
                (runtime.totalMemory()-runtime.freeMemory())>>20,runtime.maxMemory()>>20);
            nextLog=now+5_000_000_000L;
        }
        sampledAt=now;
        gcMillis=total;
    }

    private static final String[] CACHE_CLASSES = {
            "com.tnc.tnc.client.FirePillarFx", "com.tnc.tnc.client.QuakeBandFx",
            "com.tnc.tnc.client.TortoiseDeathFx", "com.tnc.tnc.client.VolcanicBossBarOverlay",
            "com.tnc.tnc.client.EpicBossHud", "com.tnc.tnc.client.DuelDirector",
            "com.tnc.tnc.client.LeviathanGhostVisual", "com.tnc.tnc.client.WindSpiritGhost",
            "com.tnc.tnc.client.YanSanctuaryLightning", "com.tnc.tnc.skyacademy.client.WindLessonVisuals",
            "com.tnc.tnc.client.MentorClient", "com.tnc.tnc.client.ManaSightClient",
            "com.tnc.tnc.world.ink.client.InkDragonDistantView"
    };

    private ClientWorldLifecycleGuard() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        sample(mc);
        if (level != lastLevel) {
            if (lastLevel != null) clearReferences(lastLevel);
            lastLevel = level;
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel level) {
            clearReferences(level);
            if (level == lastLevel) lastLevel = null;
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (lastLevel != null) clearReferences(lastLevel);
        lastLevel = null;
    }

    private static void clearReferences(ClientLevel old) {
        for (String name : CACHE_CLASSES) {
            try {
                Class<?> type = Class.forName(name, false, ClientWorldLifecycleGuard.class.getClassLoader());
                for (Field field : type.getDeclaredFields()) {
                    int m = field.getModifiers();
                    if (!Modifier.isStatic(m) || Modifier.isFinal(m)) continue;
                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value == old || value instanceof Reference<?> ref && ref.get() == old) field.set(null, null);
                }
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Optional client effect classes may not be loaded in every distribution.
            }
        }
    }
}
