package com.tnc.expedition.mixin;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Forge runs client setup callbacks concurrently. Publish the map before
// AutoConfig initialization returns, while the JVM still holds its class lock.
@Mixin(targets = "me.shedaniel.autoconfig.AutoConfig", remap = false)
abstract class AutoConfigRegistry {
    @Shadow @Final @Mutable private static Map<?, ?> holders;

    @Inject(method = "<clinit>", at = @At("RETURN"), remap = false)
    private static void expedition$protectRegistrations(CallbackInfo ci) {
        holders = new ConcurrentHashMap<>(holders);
    }
}
