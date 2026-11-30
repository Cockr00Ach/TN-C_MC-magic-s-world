package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeWorkshopParticles {
    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WarriorForgeContent.HOT_SCALE, sprites ->
                (type, world, x, y, z, vx, vy, vz) -> new Scale(world, x, y, z, vx, vy, vz, sprites));
        event.registerSpriteSet(WarriorForgeContent.STEAM, sprites ->
                (type, world, x, y, z, vx, vy, vz) -> new Steam(world, x, y, z, vx, vy, vz, sprites));
    }

    /** A thin chip whose major axis follows its velocity as seen by the camera. */
    private static final class Scale extends TextureSheetParticle {
        private final float initialSize;

        Scale(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z);
            xd = Mth.clamp(vx, -.24, .24);
            yd = .035 + Math.min(.16, Math.abs(vy) * .65);
            zd = Mth.clamp(vz, -.24, .24);
            gravity = .3f;
            friction = .93f;
            lifetime = 8 + random.nextInt(6);
            initialSize = .026f + random.nextFloat() * .024f;
            quadSize = initialSize;
            setSize(.012f, .012f);
            setColor(1, .87f, .56f);
            pickSprite(sprites);
        }

        @Override public void tick() {
            super.tick();
            float t = Math.min(1, age / (float) lifetime);
            setColor(1 - .30f * t, .86f - .60f * t, .53f * (1 - t) * (1 - t));
            alpha = 1 - t * t;
            quadSize = initialSize * (1 - .55f * t);
        }

        @Override public void render(VertexConsumer buffer, Camera camera, float partial) {
            float right = camera.getLeftVector().dot((float) xd, (float) yd, (float) zd);
            float up = camera.getUpVector().dot((float) xd, (float) yd, (float) zd);
            roll = oRoll = (float) Math.atan2(-right, up);
            super.render(buffer, camera, partial);
        }

        @Override public int getLightColor(float partial) { return LightTexture.FULL_BRIGHT; }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }

    private static final class Steam extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final float size;
        private final float drift;

        Steam(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z);
            this.sprites = sprites;
            size = .07f + .055f * random.nextFloat();
            quadSize = size * .42f;
            drift = (random.nextFloat() - .5f) * .024f;
            xd = vx * .35;
            yd = .025 + Math.min(.03, Math.abs(vy));
            zd = vz * .35;
            friction = .973f;
            gravity = -.026f;
            hasPhysics = false;
            lifetime = 15 + random.nextInt(10);
            roll = oRoll = random.nextFloat() * 6.28f;
            setColor(.85f, .91f, .91f);
            alpha = .14f;
            setSpriteFromAge(sprites);
        }

        @Override public void tick() {
            super.tick();
            float t = Math.min(1, age / (float) lifetime);
            quadSize = size * (.42f + 1.6f * t);
            alpha = Math.min(1, .35f + 5 * t) * (1 - t) * .56f;
            oRoll = roll;
            roll += drift;
            setSpriteFromAge(sprites);
        }

        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }
}
