package com.tnc.tnc.life.routes;
public final class RouteNodeRenderer implements net.minecraft.client.renderer.blockentity.BlockEntityRenderer<RouteNodeEntity> {
    private final net.minecraft.client.renderer.entity.ItemRenderer renderer;
    public RouteNodeRenderer(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context ctx){renderer=ctx.getItemRenderer();}
    public void render(RouteNodeEntity be,float partial,com.mojang.blaze3d.vertex.PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffer,int light,int overlay){com.tnc.tnc.arcana.client.ArcanaDeviceVisual.render(be,partial,pose,buffer,light,overlay);RootMotion.retrofit(be,partial,pose,buffer,light,overlay);if(be.kind()==RouteKind.ARTIFICIAL_SUN){RootMotion.sun(be,partial,pose,buffer,overlay);return;}if(be.kind()==RouteKind.ROCK_VINE){RootMotion.drill(be,partial,pose,buffer,light,overlay);return;}if(be.kind()==RouteKind.TRAP){RootMotion.trap(be,partial,pose,buffer,light,overlay);return;}if(be.kind()==RouteKind.SHELL_NUT){RootMotion.nut(be,pose,buffer,light,overlay);return;}if(be.kind()==RouteKind.GAUGE_FLOWER){RootMotion.needle(be,pose,buffer,light,overlay);return;}if(be.kind()==RouteKind.PULSE_PRESS){RootMotion.press(be,partial,pose,buffer,light,overlay);return;}if(be.kind()==RouteKind.MILL){RootMotion.mill(be,partial,pose,buffer,light,overlay);return;}if(be.kind()==RouteKind.JAW||be.kind()==RouteKind.PITCHER){
        RootMotion.draw(be,partial,pose,buffer,light,overlay);
        return;
    }
    if(be.kind()==RouteKind.SAWMILL){
        var data=be.getPersistentData();
        long time=be.getLevel().getGameTime(),age=time-data.getLong("CutTick");
        boolean moving=data.contains("CutTick")&&age>=0&&age<20;
        float phase=data.getFloat("CutPhase");
        var mc=net.minecraft.client.Minecraft.getInstance();
        var vertices=buffer.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        var dispatcher=mc.getBlockRenderer().getModelRenderer();
        pose.pushPose();
        pose.translate(.5,8.25/16,.5);
        if(moving)pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-((time%20)+partial)*36));
        pose.translate(-.5,-8.25/16,-.5);
        dispatcher.renderModel(pose.last(),vertices,be.getBlockState(),mc.getModelManager().getModel(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","block/mana_sawmill_blade")),1,1,1,light,overlay);
        pose.popPose();
        if(be.inventory.getItem(0).is(net.minecraft.tags.ItemTags.LOGS)||be.inventory.getItem(0).is(RouteContent.item("arcwood_blank"))){
            float feed=moving?Math.min(1,phase+(age+partial)/80f):phase>=1||be.progress==0?0:phase;
            pose.pushPose();pose.translate(10.4*feed/16,0,0);
            dispatcher.renderModel(pose.last(),vertices,be.getBlockState(),mc.getModelManager().getModel(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","block/mana_sawmill_stock")),1,1,1,light,overlay);
            pose.popPose();
        }
        return;
    }
    if(RouteMirrorLinks.mirror(be)){
        var state=be.getBlockState();var mc=net.minecraft.client.Minecraft.getInstance();String id=be.kind().id;
        var base=mc.getModelManager().getModel(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","block/"+id+"_base"));
        var head=mc.getModelManager().getModel(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","block/"+id+"_head"));
        var vertices=buffer.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());var dispatcher=mc.getBlockRenderer().getModelRenderer();
        dispatcher.renderModel(pose.last(),vertices,state,base,1,1,1,light,overlay);
        double yaw=Math.toRadians(180-state.getValue(RouteMirrorBlock.FACING).toYRot()),pitch=0;
        if(be.mirrorTarget!=null){var d=be.mirrorTarget.subtract(be.getBlockPos());yaw=Math.atan2(-d.getX(),-d.getZ());pitch=Math.atan2(d.getY(),Math.hypot(d.getX(),d.getZ()));}
        pose.pushPose();pose.translate(.5,.75,.5);pose.mulPose(com.mojang.math.Axis.YP.rotation((float)yaw));pose.mulPose(com.mojang.math.Axis.XP.rotation((float)pitch));pose.translate(-.5,-.75,-.5);
        dispatcher.renderModel(pose.last(),vertices,state,head,1,1,1,light,overlay);pose.popPose();return;
    }if(be.kind()!=RouteKind.INFUSER&&be.kind()!=RouteKind.CHARGER&&!com.tnc.tnc.arcana.ArcanaTechnology.device(be))return;var stack=be.inventory.getItem(0);if(stack.isEmpty())return;pose.pushPose();pose.translate(.5,be.kind()==RouteKind.INFUSER?.93:.77,.5);pose.scale(.45f,.45f,.45f);renderer.renderStatic(stack,net.minecraft.world.item.ItemDisplayContext.GROUND,light,overlay,pose,buffer,be.getLevel(),0);pose.popPose();}
}
