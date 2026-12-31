package com.tnc.mandate.mixin;

import com.tnc.mandate.DeathBar;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=KeyboardHandler.class, remap=false)
abstract class NumberKeys {
    // Intercept before vanilla hotbar selection and TN-C's next-page click queue.
    @Inject(method={"m_90893_(JIIII)V","keyPress(JIIII)V"}, at=@At("HEAD"), cancellable=true, remap=false)
    private void mandate$input(long window,int key,int scan,int action,int mods,CallbackInfo ci) {
        if (DeathBar.input(window,key,action,mods)) ci.cancel();
    }
}
