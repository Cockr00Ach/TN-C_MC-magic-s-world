package com.tnc.tnc.client.lightning;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.adventure.ElementWands;
import com.tnc.tnc.magic.RockMaul;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import org.joml.*;

/** Cache the projected gemstone from the actual hand pass, including swing, left hand and hand FOV. */
public final class WandTerminal {
    private record Tip(int tick,boolean first,float x,float y,float z) {}
    private static final java.util.Map<LivingEntity,Tip> tips=new java.util.WeakHashMap<>();
    private static final float[] HEIGHT={16,35.9f,44,43,45,43};
    public static void sample(LivingEntity owner,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack pose) {
        if(!context.firstPerson() && context!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND &&
            context!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)return;
        if(left!=(owner.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT) && RockMaul.wand(owner.getMainHandItem()))return;
        int tier=stack.getItem() instanceof ElementWands.Wand w?w.design.tier():0;
        var mc=Minecraft.getInstance();
        pose.pushPose();
        try {
            mc.getItemRenderer().getModel(stack,owner.level(),owner,owner.getId()+context.ordinal()).applyTransform(context,pose,left);
            var point=pose.last().pose().transformPosition(new Vector3f(0,(HEIGHT[java.lang.Math.min(5,tier)]-8)/16,0));
            if(context.firstPerson()) {
                point.x*=RenderSystem.getProjectionMatrix().m00();
                point.y*=RenderSystem.getProjectionMatrix().m11();
            }
            tips.put(owner,new Tip(owner.tickCount,context.firstPerson(),point.x,point.y,point.z));
        } finally {pose.popPose();}
    }
    public static Vec3 start(LivingEntity owner,PoseStack pose,float partial) {
        var tip=tips.get(owner);
        var mc=Minecraft.getInstance();
        boolean first=owner==mc.getCameraEntity()&&mc.options.getCameraType().isFirstPerson();
        if(tip!=null && first==tip.first && owner.tickCount-tip.tick<=2) {
            var proj=RenderSystem.getProjectionMatrix();
            var v=new Vector3f(first?tip.x/proj.m00():tip.x,first?tip.y/proj.m11():tip.y,tip.z);
            new Matrix3f(pose.last().pose()).invert().transform(v);
            var point=mc.gameRenderer.getMainCamera().getPosition().add(v.x,v.y,v.z);
            if(point.distanceToSqr(owner.getEyePosition(partial))<9)return point;
        }
        var look=owner.getViewVector(partial);
        double sign=owner.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT?-1:1;
        return owner.getEyePosition(partial).add(look.scale(.85)).add(look.cross(new Vec3(0,1,0)).normalize().scale(.36*sign));
    }
}
