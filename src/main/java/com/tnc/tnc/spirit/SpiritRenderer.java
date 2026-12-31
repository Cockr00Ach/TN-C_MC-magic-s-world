package com.tnc.tnc.spirit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

@Mod.EventBusSubscriber(modid="tnc", bus=Mod.EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class SpiritRenderer extends GeoEntityRenderer<NaturalSpirit> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (var info : Spirits.ALL.values()) {
            event.registerEntityRenderer(info.type().get(),ctx -> new SpiritRenderer(ctx,info));
        }
    }
    private SpiritRenderer(EntityRendererProvider.Context ctx, Spirits.Species info) {
        super(ctx,new Model(info.element().id()+"_spirit"));
        withScale(info.scale());
        shadowRadius = .68f;
        var mask = ResourceLocation.parse("tnc:textures/entity/"+info.element().id()+"_spirit_glowmask.png");
        addRenderLayer(new Glow(this,mask));
    }
    static final class Model extends GeoModel<NaturalSpirit> {
        private final ResourceLocation geo, texture, animation;
        Model(String id) {
            geo = ResourceLocation.parse("tnc:geo/entity/"+id+".geo.json");
            texture = ResourceLocation.parse("tnc:textures/entity/"+id+".png");
            animation = ResourceLocation.parse("tnc:animations/entity/"+id+".animation.json");
        }
        @Override public ResourceLocation getModelResource(NaturalSpirit e) { return geo; }
        @Override public ResourceLocation getTextureResource(NaturalSpirit e) { return texture; }
        @Override public ResourceLocation getAnimationResource(NaturalSpirit e) { return animation; }
    }
    static final class Glow extends GeoRenderLayer<NaturalSpirit> {
        private final ResourceLocation mask;
        Glow(SpiritRenderer renderer, ResourceLocation mask) {
            super(renderer);
            this.mask = mask;
        }
        @Override public void render(PoseStack pose, NaturalSpirit spirit, BakedGeoModel model,
                RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partial,
                int light, int overlay) {
            if (spirit.isInvisible()) return;
            var layer = RenderType.entityTranslucentEmissive(mask);
            getRenderer().reRender(model,pose,buffers,spirit,layer,buffers.getBuffer(layer),
                    partial,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,1,1,1,.82f);
        }
    }
}
