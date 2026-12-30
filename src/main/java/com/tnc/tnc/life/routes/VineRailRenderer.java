package com.tnc.tnc.life.routes;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;

public final class VineRailRenderer implements BlockEntityRenderer<VineRail.Cargo> {
    private final ItemRenderer items;
    public VineRailRenderer(BlockEntityRendererProvider.Context ctx){items=ctx.getItemRenderer();}
    public void render(VineRail.Cargo c,float partial,PoseStack pose,MultiBufferSource buffer,int light,int overlay){
        if(c.getLevel()==null)return;
        var dir=c.getBlockState().getValue(VineRail.FACING);
        var end=c.getBlockPos().relative(dir);
        boolean intake=c.getLevel().hasChunkAt(end)&&c.getLevel().getBlockEntity(end) instanceof RouteNodeEntity n&&RootPort.installed(n);
        if(intake){
            pose.pushPose();
            pose.translate(.5+.46*dir.getStepX(),.5+.46*dir.getStepY()+(dir.getStepY()==0?.26:0),.5+.46*dir.getStepZ());
            if(dir.getStepY()!=0)pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90*dir.getStepY()));
            else pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-dir.toYRot()));
            pose.scale(.49f,.49f,.49f);
            items.renderStatic(new net.minecraft.world.item.ItemStack(RouteContent.item("root_port")),ItemDisplayContext.NONE,light,overlay,pose,buffer,c.getLevel(),0);
            pose.popPose();
        }
        if(c.stack.isEmpty())return;
        double t=Math.max(0,Math.min(1,(c.getLevel().getGameTime()-c.arrival+partial)/VineRail.Cargo.TRAVEL));
        double d=intake?t*.71-.425:(t-.5)*.85;
        pose.pushPose();
        pose.translate(.5+d*dir.getStepX(),.5+d*dir.getStepY()+(dir.getStepY()==0?.28-.09*Math.sin(t*Math.PI):0),.5+d*dir.getStepZ());
        pose.scale(.45f,.45f,.45f);
        items.renderStatic(c.stack,ItemDisplayContext.FIXED,light,overlay,pose,buffer,c.getLevel(),0);
        pose.popPose();
    }
}
