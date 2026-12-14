package com.tnc.wonders;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tncwonders",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class FerryView extends EntityRenderer<LeafFerry>{
    FerryView(EntityRendererProvider.Context c){super(c);}
    public ResourceLocation getTextureLocation(LeafFerry f){return TextureAtlas.LOCATION_BLOCKS;}
    public void render(LeafFerry f,float yaw,float pt,PoseStack m,MultiBufferSource out,int light){m.pushPose();m.translate(0,.025*Math.sin((f.tickCount+pt)*.12),0);m.mulPose(Axis.YP.rotationDegrees(180-yaw));m.translate(-.5,0,-.5);
        var state=Wonders.PLANTS.get(Wonders.Kind.BOAT).get().defaultBlockState().setValue(WonderPlant.PHASE,2).setValue(WonderPlant.FACING,net.minecraft.core.Direction.NORTH);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state,m,out,light,OverlayTexture.NO_OVERLAY);m.popPose();}
    @SubscribeEvent public static void reg(EntityRenderersEvent.RegisterRenderers e){e.registerEntityRenderer(Wonders.FERRY.get(),FerryView::new);}
}
