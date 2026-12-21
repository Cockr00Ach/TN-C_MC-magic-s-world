package com.tnc.tnc.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LocalPlayer.class)
public interface MountChargeAccessor {
    @Accessor("jumpRidingTicks") int tnc$getChargeTicks();
    @Accessor("jumpRidingScale") void tnc$setCharge(float charge);
}
