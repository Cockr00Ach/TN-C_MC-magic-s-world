package com.tnc.tnc.mixin;

import com.tnc.tnc.skyweather.SolarClock;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = DimensionType.class, remap = false)
abstract class SkySunMixin {
    @ModifyVariable(method = {"timeOfDay(J)F", "m_63904_(J)F"}, at = @At("HEAD"),
        argsOnly = true, ordinal = 0, require = 1)
    private long tnc$seasonalSun(long dayTime) {
        return SolarClock.localTime(this, dayTime);
    }
}
