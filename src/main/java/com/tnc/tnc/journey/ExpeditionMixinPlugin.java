package com.tnc.tnc.journey;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;

/** Keeps Yazz's original Warden rewrites out of the pack's ordinary deep dark. */
public final class ExpeditionMixinPlugin implements IMixinConfigPlugin {
    private static final Set<String> GLOBAL_YAZZ_WARDEN_MIXINS = Set.of(
            "com.yd2.mixin.SculkShriekerBlockEntityMixin",
            "com.yd2.mixin.WardenAiActivityMixin",
            "com.yd2.mixin.WardenBrainReplaceMixin",
            "com.yd2.mixin.WardenReworkMixin",
            "com.yd2.mixin.WardenSpawnTrackerMixin",
            "com.yd2.mixin.WardenVibrationListenerMixin",
            "com.yd2.mixin.LivingEntityWardenDeathLengthMixin"
    );

    @Override
    public void onLoad(String packageName) {
        try {
            Class<?> api = Class.forName("com.bawnorton.mixinsquared.api.MixinCanceller");
            Class<?> registrar = Class.forName("com.bawnorton.mixinsquared.canceller.MixinCancellerRegistrar");
            Object canceller = Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "shouldCancel" -> GLOBAL_YAZZ_WARDEN_MIXINS.contains(args[1]);
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        case "toString" -> "TN-C Warden compatibility";
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            registrar.getMethod("register", api).invoke(null, canceller);
        } catch (ClassNotFoundException ignored) {
            // The service is optional when Yazz is absent.
        } catch (ReflectiveOperationException | LinkageError exception) {
            LogUtils.getLogger().error("Failed to register TN-C's Yazz compatibility", exception);
        }
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String name, IMixinInfo mixin) {}
    @Override public void postApply(String target, ClassNode node, String name, IMixinInfo mixin) {}
}
