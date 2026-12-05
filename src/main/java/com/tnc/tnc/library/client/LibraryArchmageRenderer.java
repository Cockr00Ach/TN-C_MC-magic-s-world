package com.tnc.tnc.library.client;

import com.tnc.tnc.library.mentor.LibraryArchmage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class LibraryArchmageRenderer extends GeoEntityRenderer<LibraryArchmage> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LibraryArchmage.TYPE, LibraryArchmageRenderer::new);
    }

    public LibraryArchmageRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .4f;
    }
    private record Point(long tick, Vec3 position) {}
    private static final Map<LibraryArchmage, Point[]> SOCKETS = new WeakHashMap<>();

    private static int index(String name) {
        return switch (name) { case "staff_tip" -> 0; case "staff_heel" -> 1; case "left_palm" -> 2; default -> -1; };
    }

    /** World-space pivot from the last visible render, including GeckoLib blends and interpolated body yaw. */
    public static Vec3 socket(LibraryArchmage mage, String name) {
        int i = index(name);
        Point[] points = SOCKETS.get(mage);
        if (points == null || i < 0 || points[i] == null || mage.level().getGameTime() - points[i].tick > 2)
            return null;
        return points[i].position;
    }

    @Override public void renderRecursively(PoseStack pose, LibraryArchmage mage, GeoBone bone, RenderType type,
            MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light,
            int overlay, float red, float green, float blue, float alpha) {
        int i = index(bone.getName());
        if (i >= 0) bone.setTrackingMatrices(true);
        super.renderRecursively(pose, mage, bone, type, buffers, vertices, reRender, partial, light,
                overlay, red, green, blue, alpha);
        if (i >= 0 && !reRender) {
            var pos = bone.getWorldPosition();
            SOCKETS.computeIfAbsent(mage, k -> new Point[3])[i] =
                    new Point(mage.level().getGameTime(), new Vec3(pos.x, pos.y, pos.z));
        }
    }

    private static final class Model extends GeoModel<LibraryArchmage> {
        private static final ResourceLocation GEO = id("geo/entity/astral_archmage.geo.json");
        private static final ResourceLocation TEX = id("textures/entity/astral_archmage.png");
        private static final ResourceLocation ANIM = id("animations/astral_archmage.animation.json");
        private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("tnc", path); }
        @Override public ResourceLocation getModelResource(LibraryArchmage mage) { return GEO; }
        @Override public ResourceLocation getTextureResource(LibraryArchmage mage) { return TEX; }
        @Override public ResourceLocation getAnimationResource(LibraryArchmage mage) { return ANIM; }
    }
}
