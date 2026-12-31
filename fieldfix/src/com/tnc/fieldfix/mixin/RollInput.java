package com.tnc.fieldfix.mixin;

import net.minecraftforge.event.TickEvent;
import net.saksolm.monsterexpansion.input.KeyInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="net.saksolm.monsterexpansion.event.RollEventsClient", remap=false)
abstract class RollInput {
    @Inject(method="onClientTick",at=@At("HEAD"),cancellable=true)
    private static void fieldfix$singleInput(TickEvent.ClientTickEvent e, CallbackInfo ci){
        if (e.phase==TickEvent.Phase.END) while (KeyInit.ROLL_KEY.consumeClick()) {}
        ci.cancel();
    }
    // Monster Expansion ordinarily infers rolling state from the animation id.
    // That would add a second velocity and block attacks independently of TN-C.
    @Inject(method="onPlayerTick",at=@At("HEAD"),cancellable=true)
    private static void fieldfix$visualOnly(TickEvent.PlayerTickEvent e, CallbackInfo ci){ ci.cancel(); }
}
