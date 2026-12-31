package com.tnc.mandate.mixin;

import dev.mian.ronova.client.RonovaKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=RonovaKeys.class, remap=false)
abstract class Defaults {
    // Keep manual rebindings possible, but avoid reserving R and X on first load.
    @ModifyConstant(method="register",constant=@Constant(intValue=82),remap=false)
    private static int mandate$cast(int original) { return -1; }
    @ModifyConstant(method="register",constant=@Constant(intValue=88),remap=false)
    private static int mandate$wheel(int original) { return -1; }

    @Redirect(method="slot",at=@At(value="INVOKE",target="Ldev/mian/ronova/client/skills/SkillBinds;casts()Z"),remap=false)
    private static boolean mandate$direct() {
        return com.tnc.mandate.DeathBar.direct() || dev.mian.ronova.client.skills.SkillBinds.casts();
    }
}
