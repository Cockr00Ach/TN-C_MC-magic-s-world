package com.tnc.tnc.mount;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class BeastmasterRenderer extends GeoEntityRenderer<Beastmaster> {
    private static final ResourceLocation GEO=ResourceLocation.parse("tnc:geo/entity/beastmaster.geo.json");
    private static final ResourceLocation SKIN=ResourceLocation.parse("tnc:textures/entity/beastmaster.png");
    private static final ResourceLocation ANIM=ResourceLocation.parse("tnc:animations/entity/beastmaster.animation.json");
    private BeastmasterRenderer(EntityRendererProvider.Context ctx){
        super(ctx,new Model());
        shadowRadius=.46F;
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(Beastmaster.NPC.get(),BeastmasterRenderer::new);
    }
    private static final class Model extends GeoModel<Beastmaster> {
        @Override public ResourceLocation getModelResource(Beastmaster npc){return GEO;}
        @Override public ResourceLocation getTextureResource(Beastmaster npc){return SKIN;}
        @Override public ResourceLocation getAnimationResource(Beastmaster npc){return ANIM;}
    }
}
