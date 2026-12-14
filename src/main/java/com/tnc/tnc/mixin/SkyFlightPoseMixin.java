package com.tnc.tnc.mixin;

import com.tnc.tnc.life.routes.RouteMechItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class SkyFlightPoseMixin {
    @Inject(method={"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V","m_6973_(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
        at=@At("TAIL"),remap=false,require=1)
    private void tnc$flightPose(LivingEntity entity,float walk,float swing,float age,float yaw,float pitch,CallbackInfo callback){
        if(com.tnc.tnc.life.routes.mech.MachIntegration.active()||!(entity instanceof Player player)||!player.isFallFlying()||player.isUsingItem()
            ||!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RouteMechItem))return;
        var model=(PlayerModel<?>)(Object)this;
        double movement=player.isLocalPlayer()?player.getDeltaMovement().length()
            :Math.sqrt(player.distanceToSqr(player.xo,player.yo,player.zo));
        float intensity=(float)Math.max(0,Math.min(1,(movement-.9)/2.5));
        if(player.isShiftKeyDown()){
            model.rightArm.xRot=.34f;
            model.leftArm.xRot=.34f;
            model.rightArm.zRot=.61f;
            model.leftArm.zRot=-.61f;
            model.rightLeg.xRot=-.21f;
            model.leftLeg.xRot=.15f;
        }else{
            model.rightArm.xRot=.33f+.47f*intensity;
            model.leftArm.xRot=.33f+.47f*intensity;
            model.rightArm.zRot=.16f-.11f*intensity;
            model.leftArm.zRot=-.16f+.11f*intensity;
            model.rightLeg.xRot=.08f;
            model.leftLeg.xRot=-.08f;
        }
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }
}
