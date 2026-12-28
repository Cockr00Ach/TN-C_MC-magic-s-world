package com.tnc.tnc.life.routes;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.resources.ResourceLocation;

final class RootMotion {
    static void retrofit(RouteNodeEntity n,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        switch(n.kind()){
            case RESTRAINT,PRESSURE_PLATE,PROVOKER,HOOD,RELIEF,VAULT,DIMENSION_PRISM,SINGULARITY,NURTURE,SOLAR,LUNAR,FAR_MIRROR,OBSERVATORY,ABYSS_TOWER,LAMP -> {}
            default -> {return;}
        }
        var level=n.getLevel();
        if(level==null)return;
        if(n.kind()==RouteKind.RELIEF){
            long when=n.getPersistentData().getLong("VentStart");
            float t=when>0?Math.max(0,Math.min(1,(level.getGameTime()-when+partial)/24f)):0;
            part(n,"relief_wheel",360*t*(2-t),pose,buffers,light,overlay);
        }
        for(var dir:net.minecraft.core.Direction.values()){
            if(dir==net.minecraft.core.Direction.DOWN)continue;
            var state=level.getBlockState(n.getBlockPos().relative(dir));
            if(!(state.getBlock() instanceof RouteWireBlock)||!state.getValue(RouteWireBlock.ARMS.get(dir.getOpposite())))continue;
            if(dir==net.minecraft.core.Direction.UP)part(n,"realm_top",0,pose,buffers,light,overlay);
            else part(n,"realm_coupler",switch(dir){case WEST->0;case EAST->180;case NORTH->-90;default->90;},pose,buffers,light,overlay);
        }
    }
    private static void part(RouteNodeEntity n,String model,float angle,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var mc=Minecraft.getInstance();
        pose.pushPose();pose.translate(.5,0,.5);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(angle));pose.translate(-.5,0,-.5);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
            n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/"+model)),1,1,1,light,overlay);
        pose.popPose();
    }
    static void sun(RouteNodeEntity n,float partial,PoseStack pose,MultiBufferSource buffers,int overlay){
        var mc=Minecraft.getInstance();
        var tag=n.getPersistentData();
        boolean lit=tag.getBoolean("Ignited");
        float strength=lit?1:tag.getInt("SunLight")*.01f;
        float time=n.getLevel().getGameTime()%36000+partial;
        float scale=(lit?3.65f:1.15f+strength*1.65f)+.045f*(float)Math.sin(time*.055);
        for(int i=0;i<3;i++){
            pose.pushPose();
            pose.translate(.5,3.55+.1*Math.sin(time*.035),.5);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(time*(i==1?-.4f:.5f)));
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(i==1?63:i==2?-54:0));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(i==0?18:time*(i==1?.7f:-.6f)));
            float size=scale*(1+i*.115f);
            pose.scale(size,size,size);
            pose.translate(-.5,-.5,-.5);
            mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
                n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc",i==0?"block/sun_orb":"block/sun_halo")),1,1,1,15728880,overlay);
            pose.popPose();
        }
    }
    static void drill(RouteNodeEntity n,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var mc=Minecraft.getInstance();var t=n.getPersistentData();
        var dir=t.contains("Facing")?net.minecraft.core.Direction.from3DDataValue(t.getInt("Facing")):net.minecraft.core.Direction.NORTH;
        float progress=t.contains("DrillAt")?Math.max(0,Math.min(1,(n.getLevel().getGameTime()-t.getLong("DrillAt")+partial)/10f)):0;
        pose.pushPose();pose.translate(.5,.4375,.5);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180-dir.toYRot()));
        for(int i=0;i<2;i++){
            pose.pushPose();
            if(i==1){
                pose.translate(0,0,-.055*Math.sin(progress*Math.PI));
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(360*progress));
            }
            pose.translate(-.5,-.4375,-.5);
            mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
                n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc",i==0?"block/rock_vine_head":"block/rock_vine_auger")),1,1,1,light,overlay);
            pose.popPose();
        }
        pose.popPose();
    }
    static void trap(RouteNodeEntity n,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var mc=Minecraft.getInstance();
        if(mc.player!=null&&mc.player.getUUID().equals(n.owner)&&mc.player.getMainHandItem().getItem() instanceof RouteMeterItem)
            net.minecraft.client.renderer.LevelRenderer.renderLineBox(pose,buffers.getBuffer(net.minecraft.client.renderer.RenderType.lines()),0,0,0,1,.24,1,.35f,1,.72f,.9f);
        double left=n.getPersistentData().getLong("MealEnd")-n.getLevel().getGameTime()-partial;
        if(left<=0)return;
        double rise=Math.min(1,Math.min(160-left,left)/7);
        pose.pushPose();
        pose.translate(.5,.1,.5);
        pose.scale(1,(float)Math.max(.04,rise*(1+.035*Math.sin(left*.25))),1);
        pose.translate(-.5,-.1,-.5);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
            n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/lure_pitcher_jaw")),1,1,1,light,overlay);
        pose.popPose();
    }
    static void nut(RouteNodeEntity n,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(ShellNut.hp(n)==0)return;
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180-ShellNut.front(n).toYRot()));
        pose.translate(-.5,0,-.5);
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
            n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/shell_nut_body")),1,1,1,light,overlay);
        pose.popPose();
    }
    static void needle(RouteNodeEntity n,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        int pct=n.getPersistentData().getInt("WorkshopPressure");
        pose.pushPose();
        pose.translate(.5,.5,0);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(67.5f-.9f*pct));
        pose.translate(-.5,-.5,0);
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
            n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/gauge_needle")),1,1,1,light,overlay);
        pose.popPose();
    }
    static void press(RouteNodeEntity n,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(CrownTrial.active(n)){
            var mc=Minecraft.getInstance();
            pose.pushPose();pose.translate(.5,1,.5);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((n.getLevel().getGameTime()%360+partial)*2));
            float w=PressureBriar.roots(n)==0?1.6f:1f;pose.scale(w,1,w);pose.translate(-.5,0,-.5);
            mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
                n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/crown_flower")),1,1,1,light,overlay);
            pose.popPose();
        }
        int roots=PressureBriar.roots(n);
        for(int i=0;i<2;i++)if((roots&(1<<i))!=0){
            var renderer=Minecraft.getInstance();
            renderer.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
                n.getBlockState(),renderer.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc",i==0?"block/briar_north":"block/briar_south")),1,1,1,light,overlay);
        }
        long age=n.getLevel().getGameTime()-n.getPersistentData().getLong("LastStroke");
        double phase=(age+partial)/20.0;
        double lift=age>=0&&age<20&&n.getPersistentData().contains("LastStroke")?
                Math.pow(Math.sin(Math.PI*phase),4):0;
        pose.pushPose();
        pose.translate(0,-4.5*lift/16,0);
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
            n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/pulse_ram")),1,1,1,light,overlay);
        pose.popPose();
    }
    static void mill(RouteNodeEntity n,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var t=n.getPersistentData();long elapsed=n.getLevel().getGameTime()-t.getLong("Turn");
        double frame=t.contains("Turn")?Math.min(40,Math.max(0,elapsed+partial)):0;
        pose.pushPose();pose.translate(.5,0,.5);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float)(frame*9)));
        pose.translate(-.5,0,-.5);
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
            n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/hand_mill_rotor")),1,1,1,light,overlay);
        pose.popPose();
    }
    static void draw(RouteNodeEntity n,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var t=n.getPersistentData();
        boolean jaw=n.kind()==RouteKind.JAW;
        long elapsed=n.getLevel().getGameTime()-t.getLong("RootStroke");
        double time=t.contains("RootStroke")?t.getInt("RootFrame")+Math.min(1,Math.max(0,(elapsed+partial)/20.0)):0;
        if(jaw&&JawWinch.mode(n)==1)time*=1.5;
        double bite=Math.max(0,1-Math.abs(time-2.4)*2.3)+Math.max(0,1-Math.abs(time-4.2)*2.3);
        if(jaw&&JawWinch.mode(n)==2)bite*=.78;
        var mc=Minecraft.getInstance();
        pose.pushPose();
        if(jaw){
            pose.translate(.5,7.0/16,.25);
            pose.mulPose(com.mojang.math.Axis.XP.rotation((float)(-.60+.55*bite)));
            pose.translate(-.5,-7.0/16,-.25);
        }
        else {
            double lift=Math.min(1,Math.max(0,Math.min(time,12-time)));
            pose.translate(.5,12.0/16,4.0/16);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float)(-19.48*(1-lift))));
            pose.translate(-.5,-12.0/16,-4.0/16);
        }
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
            n.getBlockState(),mc.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("tnc","block/"+n.kind().id+(jaw?"_head":"_lid"))),1,1,1,light,overlay);
        pose.popPose();
        if(jaw&&!n.inventory.getItem(0).isEmpty()&&bite<.6){
            pose.pushPose();pose.translate(.5,.5,.77-Math.min(1,time/2)*.24);
            float scale=(float)(.16*(1-bite));pose.scale(scale,scale,scale);
            mc.getItemRenderer().renderStatic(n.inventory.getItem(0),net.minecraft.world.item.ItemDisplayContext.FIXED,light,overlay,pose,buffers,n.getLevel(),0);
            pose.popPose();
        }
    }
}
