package com.tnc.tnc.mixin;

import com.tnc.tnc.skyweather.SkyColors;
import com.tnc.tnc.skyweather.SkyPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=Biome.class,remap=false)
abstract class SkySeasonMixin {
    @Inject(method={"getGrassColor(DD)I","m_47464_(DD)I"},at=@At("RETURN"),cancellable=true,require=1)
    private void tnc$grass(double x,double z,CallbackInfoReturnable<Integer> out){
        var phase=SkyColors.forBiome(this);
        if(phase!=null)out.setReturnValue(SkyPhase.tint(out.getReturnValue(),phase.grass));
    }
    @Inject(method={"getFoliageColor()I","m_47542_()I"},at=@At("RETURN"),cancellable=true,require=1)
    private void tnc$leaves(CallbackInfoReturnable<Integer> out){
        var phase=SkyColors.forBiome(this);
        if(phase!=null)out.setReturnValue(SkyPhase.tint(out.getReturnValue(),phase.leaves));
    }
    @Inject(method={"getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;",
                    "m_264600_(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"},
            at=@At("RETURN"),cancellable=true,require=1)
    private void tnc$snow(BlockPos pos,CallbackInfoReturnable<Biome.Precipitation> out){
        var phase=SkyColors.forBiome(this);
        if(phase!=null && phase.winter() && out.getReturnValue()==Biome.Precipitation.RAIN)
            out.setReturnValue(Biome.Precipitation.SNOW);
    }
}
