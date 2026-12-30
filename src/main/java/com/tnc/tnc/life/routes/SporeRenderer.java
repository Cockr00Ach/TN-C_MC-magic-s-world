package com.tnc.tnc.life.routes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

final class SporeRenderer extends EntityRenderer<SporeCarrier> {
    SporeRenderer(EntityRendererProvider.Context c){super(c);shadowRadius=.58f;}
    @Override public ResourceLocation getTextureLocation(SporeCarrier entity){return TextureAtlas.LOCATION_BLOCKS;}
    @Override public void render(SporeCarrier m,float yaw,float partial,PoseStack p,MultiBufferSource buf,int light){
        p.pushPose();
        p.mulPose(Axis.YP.rotationDegrees(180-Mth.rotLerp(partial,m.yBodyRotO,m.yBodyRot)));
        float inhale=m.windup()==0?0:(m.windup()+partial)/60f;
        float gait=Mth.sin(m.walkAnimation.position(partial)*1.6f)*Math.min(1,m.walkAnimation.speed(partial)*3);
        float age=m.tickCount+partial;
        float spread=m.exposed()?1:inhale*.65f;
        p.scale(1.38f,1.38f,1.38f);
        p.translate(-.5,0,-.5);
        for(int sign:new int[]{-1,1}){
            p.pushPose();
            p.translate(0,Math.max(0,sign*gait)*.083,sign*gait*.08);
            part(sign<0?"tripod_a":"tripod_b",p,buf,light);p.popPose();
        }
        p.translate(0,.013*Mth.sin(age*.18f)+.018*Math.abs(gait),0);
        part("thorax",p,buf,light);
        p.pushPose();p.translate(0,.31,.25);p.mulPose(Axis.XP.rotationDegrees(inhale*19));p.translate(0,-.31,-.25);
        part("head",p,buf,light);p.popPose();
        for(int sign:new int[]{-1,1}){
            p.pushPose();p.translate(.5,.6,.5);p.mulPose(Axis.ZP.rotationDegrees(sign*spread*32));
            p.translate(-.5,-.6,-.5);part(sign<0?"left":"right",p,buf,light);p.popPose();
        }
        p.pushPose();p.translate(.5,.32,.61);float scale=1+inhale*.21f;
        p.scale(scale,scale,scale);p.translate(-.5,-.32,-.61);
        part("belly",p,buf,m.exposed()?LightTexture.FULL_BRIGHT:light);p.popPose();
        p.pushPose();p.translate(0,inhale*.08+.015*Mth.sin(age*.22f),0);
        part("cap",p,buf,inhale>.8?LightTexture.FULL_BRIGHT:light);p.popPose();
        p.popPose();super.render(m,yaw,partial,p,buf,light);
    }
    private static void part(String path,PoseStack p,MultiBufferSource buf,int light){
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(p.last(),buf.getBuffer(Sheets.cutoutBlockSheet()),
            Blocks.MOSS_BLOCK.defaultBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/spore_"+path)),1,1,1,light,OverlayTexture.NO_OVERLAY);
    }
}
