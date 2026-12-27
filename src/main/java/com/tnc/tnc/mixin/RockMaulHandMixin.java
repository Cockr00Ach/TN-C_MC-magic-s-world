package com.tnc.tnc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.RockMaul;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class RockMaulHandMixin {
    @Inject(method={"renderItem","m_269530_"},at=@At("HEAD"),remap=false,require=1)
    private void tnc$stoneHand(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,
            PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci) {
        if(!RockMaul.wand(stack)) return;
        // Both hand layers isolate their own pose. Let the original renderer draw the actual wand.
        float t=entity.getAttackAnim(Minecraft.getInstance().getFrameTime());
        if(!RockMaul.visible(entity)) {
            com.tnc.tnc.client.lightning.WandTerminal.sample(entity,stack,context,left,pose);
            com.tnc.tnc.client.MountainAura.draw(entity,stack,context,left,pose,buffers,t,false);
            return;
        }
        var data=entity.getPersistentData();
        int step=data.getInt("TncMaulAnim");
        t=Math.min(1,Math.max(0,(entity.tickCount-data.getInt("TncMaulStart")
            +Minecraft.getInstance().getFrameTime())/(step==3?12f:9f)));
        float lift=(float)Math.sin(Math.PI*Math.min(1,t/.32f));
        float slam=(float)Math.sin(Math.PI*Math.max(0,(t-.32f)/.68f));
        float side=left?-1:1;
        float scale=context.firstPerson()?.65f:1f;
        boolean held=context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        // Pivot around the calibrated grip, not the centre of the inventory model.
        if(held)pose.translate(0,-1.91910/16,1.54370/16);
        if(step==1 || step==2){
            float arc=side*(step==1?1:-1)*(float)Math.sin(2*Math.PI*t);
            if(!held)pose.translate(.26*arc*scale,.08*slam,-.18*slam);
            pose.mulPose(Axis.YP.rotationDegrees(62*arc*scale));
            pose.mulPose(Axis.ZP.rotationDegrees(36*arc*scale));
            slam*=.25f;
        }
        if(!held)pose.translate(side*.04,scale*(.14*lift-.16*slam),-.08*slam);
        pose.mulPose(Axis.ZP.rotationDegrees(side*(14+12*lift-25*slam)));
        pose.mulPose(Axis.XP.rotationDegrees(scale*(26*lift-48*slam)));
        if(held)pose.translate(0,1.91910/16,-1.54370/16);
        com.tnc.tnc.client.lightning.WandTerminal.sample(entity,stack,context,left,pose);
        com.tnc.tnc.client.MountainAura.draw(entity,stack,context,left,pose,buffers,t,true);
    }
}
