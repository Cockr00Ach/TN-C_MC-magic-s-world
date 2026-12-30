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

/** Releases client-only world references and keeps custom dimensions shader-safe. */
@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class ClientWorldLifecycleGuard {
    private static ClientLevel lastLevel;
    private static boolean shaderOverride;
    private static boolean changed;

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
        if (level != lastLevel) {
            if (lastLevel != null) clearReferences(lastLevel);
            lastLevel = level;
        }
        // 只有 Ink 是强制无光影的水墨场景；天空岛、衍和其他 tnc 维度保留玩家的光影。
        boolean custom = level != null && level.dimension().equals(
                com.tnc.tnc.world.ink.InkRealmTravel.INK_REALM);
        if (custom != shaderOverride) {
            setShaders(!custom);
            shaderOverride = custom;
            changed = true;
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
        if (shaderOverride) setShaders(true);
        shaderOverride = false;
        changed = false;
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

    private static void setShaders(boolean enabled) {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            Object config = api.getMethod("getConfig").invoke(instance);
            boolean current = (boolean) config.getClass().getMethod("areShadersEnabled").invoke(config);
            if (current != enabled) config.getClass().getMethod("setShadersEnabledAndApply", boolean.class)
                    .invoke(config, enabled);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Oculus/Iris is optional.
        }
    }
}
