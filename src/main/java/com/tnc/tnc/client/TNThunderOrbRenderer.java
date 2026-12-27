package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.client.lightning.*;
import com.tnc.tnc.magic.TNThunderOrbEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class TNThunderOrbRenderer extends EntityRenderer<TNThunderOrbEntity> {
    public TNThunderOrbRenderer(EntityRendererProvider.Context context) {super(context);}
    @Override public ResourceLocation getTextureLocation(TNThunderOrbEntity e) {
        return ResourceLocation.parse("tnc:textures/entity/beam_white.png");
    }
    @Override public void render(TNThunderOrbEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        var cam=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(e.getPosition(partial));
        if(FirstPersonSpellView.own(e.visualOwner()) && cam.lengthSqr()<1)return;
        float r=e.grade()==3?1.32f:e.grade()==2?.49f:.33f;
        StormWeave.orb(buffers.getBuffer(LightningRenderTypes.BOLT),pose.last().pose(),0,0,0,r,
            LightningTheme.GOLD,1,e.tickCount+partial+e.getId()%31,cam.x,cam.y,cam.z);
    }
}
