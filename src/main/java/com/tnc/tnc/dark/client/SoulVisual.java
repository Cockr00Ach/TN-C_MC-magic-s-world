package com.tnc.tnc.dark.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.dark.TNDarkSummonEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import java.util.WeakHashMap;

public final class SoulVisual {
    private static final WeakHashMap<TNDarkSummonEntity,LivingEntity> bodies=new WeakHashMap<>();
    public static MultiBufferSource ink(MultiBufferSource source) {
        return type->new VertexConsumerWrapper(source.getBuffer(type)){
            @Override public VertexConsumer color(int r,int g,int b,int a){parent.color(2,1,4,a);return this;}
            @Override public VertexConsumer overlayCoords(int a,int b){parent.overlayCoords(OverlayTexture.NO_OVERLAY);return this;}
            @Override public void vertex(float x,float y,float z,float r,float g,float b,float a,
                    float u,float v,int overlay,int light,float nx,float ny,float nz) {
                parent.vertex(x,y,z,.008f,.004f,.015f,a,u,v,OverlayTexture.NO_OVERLAY,light,nx,ny,nz);
            }
        };
    }
    public static boolean draw(TNDarkSummonEntity s,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        var type=s.soul();
        if(type==null)return false;
        var model=bodies.get(s);
        if(model==null || model.getType()!=type) {
            if(!(type.create(s.level()) instanceof LivingEntity body) || body instanceof TNDarkSummonEntity)return false;
            bodies.put(s,model=body);
        }
        model.moveTo(s.getX(),s.getY(),s.getZ(),s.getYRot(),s.getXRot());
        model.xo=s.xo;model.yo=s.yo;model.zo=s.zo;
        model.yBodyRotO=s.yBodyRotO;model.yBodyRot=s.yBodyRot;
        model.yHeadRotO=s.yHeadRotO;model.yHeadRot=s.yHeadRot;
        model.yRotO=s.yRotO;model.xRotO=s.xRotO;
        model.setDeltaMovement(s.getDeltaMovement());
        if(model.tickCount!=s.tickCount)model.walkAnimation.update(s.walkAnimation.speed(),1f);
        model.tickCount=s.tickCount;
        model.attackAnim=s.attackAnim; model.oAttackAnim=s.oAttackAnim;
        model.swinging=s.swinging;model.swingTime=s.swingTime;model.deathTime=s.deathTime;
        var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(model);
        pose.pushPose();
        try {renderer.render(model,yaw,partial,pose,ink(buffers),light);}
        finally {pose.popPose();}
        return true;
    }
}
