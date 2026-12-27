package com.tnc.tnc.tribe.client;

import com.tnc.tnc.tribe.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ResidentRenderer extends GeoEntityRenderer<Resident> {
    private static final class Model extends GeoModel<Resident> {
        @Override public ResourceLocation getModelResource(Resident npc){return npc.role.geo;}
        @Override public ResourceLocation getTextureResource(Resident npc){return npc.role.texture;}
        @Override public ResourceLocation getAnimationResource(Resident npc){return npc.role.animation;}
    }
    private ResidentRenderer(EntityRendererProvider.Context context,Role role) {
        super(context,new Model());
        shadowRadius=role.tribe==Tribe.TIDEGLASS?0:role.width*.43f;
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        for(Role role:Role.values())event.registerEntityRenderer(role.type,context->new ResidentRenderer(context,role));
    }
}
