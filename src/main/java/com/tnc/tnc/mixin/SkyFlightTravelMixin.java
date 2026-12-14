package com.tnc.tnc.mixin;

import com.tnc.tnc.life.routes.mech.SkyFlight;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class SkyFlightTravelMixin {
    @Inject(method={"travel","m_7023_"},at=@At("HEAD"),cancellable=true,remap=false,require=1)
    private void tnc$brakeTravel(Vec3 input,CallbackInfo callback){
        if(!((Object)this instanceof Player player)||!SkyFlight.braking(player))return;
        if(player.isControlledByLocalInstance()){
            player.move(MoverType.SELF,player.getDeltaMovement());
            player.fallDistance=0;
        }
        callback.cancel();
    }
}
