package com.tnc.tnc.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The cup layer owns the actor's hands during the film; inventory remains untouched. */
@Mixin(value=ItemInHandLayer.class,priority=1100)
public abstract class OpeningHeldItemMixin {
    @Inject(method={"renderArmWithItem","m_117184_"},at=@At("HEAD"),remap=false,cancellable=true,require=1)
    private void openingProp(LivingEntity entity,ItemStack stack,ItemDisplayContext context,HumanoidArm arm,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo callback){
        if(arm==entity.getMainArm() && !stack.isEmpty() && com.tnc.tnc.client.DuelDirector.duelStaff(entity)){
            boolean left=arm==HumanoidArm.LEFT;
            float side=left?1:-1;
            pose.pushPose();
            try{
                pose.translate(side*5/16.,2/16.,0);
                pose.mulPose(com.mojang.math.Axis.ZP.rotation(-side*.105f));
                pose.mulPose(com.mojang.math.Axis.XP.rotation(com.tnc.tnc.client.DuelDirector.gripAngle(entity)));
                pose.translate(side/16.,10/16.,-2/16.);
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
                Minecraft.getInstance().getItemRenderer().renderStatic(entity,stack,context,left,pose,buffers,
                    entity.level(),light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,entity.getId());
            }finally{
                pose.popPose();
            }
            callback.cancel();
            return;
        }
        if(com.tnc.tnc.tavern.client.TavernOpeningScene.active()&&entity==Minecraft.getInstance().player)callback.cancel();
    }
}
