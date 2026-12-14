package com.tnc.animalclient;

import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import java.io.IOException;

@Mod("tncanimals")
public final class AnimalClient {
    static final Logger LOG=LogUtils.getLogger();

    @Mod.EventBusSubscriber(modid="tncanimals",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Client {
        private static final java.util.List<EntityType<? extends Mob>> tracked=new java.util.ArrayList<>();

        @SubscribeEvent
        public static void check(EntityRenderersEvent.AddLayers event) {
            int active=0;
            for (EntityType<? extends Mob> type:tracked) {
                var key=ForgeRegistries.ENTITY_TYPES.getKey(type);
                Object renderer=event.getEntityRenderer(type);
                boolean expected=Rig.usesLandMountRenderer(String.valueOf(key))
                    ? renderer!=null && renderer.getClass().getName().equals("com.tnc.tnc.mount.client.LandMountRenderer")
                    : renderer instanceof View;
                if (expected) active++;
                else LOG.warn("TN-C renderer missing or replaced: {}",key);
            }
            LOG.info("TN-C animated animal renderers active: {}/57",active);
        }

        @SubscribeEvent(priority=EventPriority.LOWEST)
        @SuppressWarnings("unchecked")
        public static void register(EntityRenderersEvent.RegisterRenderers event) throws IOException {
            tracked.clear();
            for (String id:Rig.species()) {
                ResourceLocation key=ResourceLocation.fromNamespaceAndPath(id.split(":")[0],id.split(":")[1]);
                if (!ForgeRegistries.ENTITY_TYPES.containsKey(key)) {
                    LOG.warn("TN-C animal not installed: {}",id);
                    continue;
                }
                var type=(EntityType<? extends Mob>)ForgeRegistries.ENTITY_TYPES.getValue(key);
                tracked.add(type);
                // Verify all species in AddLayers, but leave the three native renderers intact.
                if (Rig.usesLandMountRenderer(id)) continue;
                var rig=new Rig(key.getPath());
                event.registerEntityRenderer(type,(EntityRendererProvider<Mob>)ctx->new View(ctx,key,rig));
            }
            LOG.info("TN-C animated animal renderers tracked: {}/57",tracked.size());
        }
    }

    private static final class View extends MobRenderer<Mob,AnimalModel> {
        private final ResourceLocation texture;
        View(EntityRendererProvider.Context ctx,ResourceLocation key,Rig rig) {
            super(ctx,new AnimalModel(key,rig),Math.min(2,rig.length*.22f));
            texture=ResourceLocation.fromNamespaceAndPath("tncanimals","textures/"+key.getPath()+".png");
            if (model.air || model.school) shadowRadius=0;
        }

        @Override public ResourceLocation getTextureLocation(Mob mob) { return texture; }

        @Override public boolean shouldRender(Mob mob, Frustum camera, double x,double y,double z) {
            if (super.shouldRender(mob,camera,x,y,z)) return true;
            // The server caps giant hitboxes. Cull against the whole silhouette, including fins.
            double extra=model.school?6:model.rig.length*(model.air?1.6:1.1);
            return mob.shouldRender(x,y,z) && camera.isVisible(mob.getBoundingBoxForCulling().inflate(extra));
        }
    }
}
