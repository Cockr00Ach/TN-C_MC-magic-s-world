package com.tnc.tnc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.client.DuelDirector;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=LivingEntityRenderer.class,priority=500)
public abstract class YanGripMixin {
    @Inject(method={"render","m_7392_"},at=@At(value="INVOKE",
        target="Lnet/minecraft/client/model/EntityModel;m_6973_(Lnet/minecraft/world/entity/Entity;FFFFF)V",
        shift=At.Shift.AFTER),remap=false,require=0)
    private void yanAfterAnimation(LivingEntity player,float yaw,float partial,PoseStack pose,
                                   MultiBufferSource buffers,int light,CallbackInfo callback){
        if(!DuelDirector.duelStaff(player))return;
        if(!(((RenderLayerParent<?,?>)(Object)this).getModel() instanceof PlayerModel<?> model))return;
        boolean left=player.getMainArm()==HumanoidArm.LEFT;
        var arm=left?model.leftArm:model.rightArm;
        arm.setPos(left?5:-5,2,0);
        arm.setRotation(DuelDirector.gripAngle(player),0,left?-.105f:.105f);
        (left?model.leftSleeve:model.rightSleeve).copyFrom(arm);
    }
}
