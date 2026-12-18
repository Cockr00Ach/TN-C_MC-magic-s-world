package com.tnc.tnc.journey;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "tnc")
public final class MireheartEncounter {
    private static final String CANDIDATE = "TncMireheartCandidate";
    private static final String MARK = "tnc_mireheart";
    private static final String NEXT_PULSE = "TncMireheartNextPulse";
    private static final String WARNING = "TncMireheartWarning";
    private static final double RADIUS = 5.0;
    private static final DustParticleOptions MOSS = new DustParticleOptions(new Vector3f(0.66f, 0.85f, 0.31f), 1.3f);

    private MireheartEncounter() {}

    @SubscribeEvent
    public static void choose(MobSpawnEvent.FinalizeSpawn event) {
        if (!(event.getEntity() instanceof Slime slime) || event.getSpawnType() != MobSpawnType.NATURAL) return;
        ServerLevel level = event.getLevel().getLevel();
        BlockPos pos = slime.blockPosition();
        if (!level.dimension().equals(Level.OVERWORLD)
                || pos.getY() + 3 < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ())
                || !level.getBiome(pos).is(Biomes.SWAMP) && !level.getBiome(pos).is(Biomes.MANGROVE_SWAMP)
                || slime.getRandom().nextInt(7) != 0) return;
        slime.getPersistentData().putBoolean(CANDIDATE, true);
    }

    @SubscribeEvent
    public static void assemble(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Slime slime)
                || !slime.getPersistentData().getBoolean(CANDIDATE)) return;
        slime.getPersistentData().remove(CANDIDATE);
        if (event.loadedFromDisk() || slime.getSize() < 2) return;
        int original = slime.getSize();
        slime.setSize(5, true);
        if (!level.noCollision(slime)) {
            slime.setSize(original, true);
            return;
        }
        slime.addTag(MARK);
        slime.setCustomName(Component.translatable("entity.tnc.mireheart"));
        slime.getPersistentData().putLong(NEXT_PULSE, level.getGameTime() + 65);
    }

    @SubscribeEvent
    public static void pulse(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Slime slime) || !slime.getTags().contains(MARK)
                || !(slime.level() instanceof ServerLevel level) || !slime.isAlive()) return;
        var state = slime.getPersistentData();
        long now = level.getGameTime();
        if (!state.contains(WARNING)) {
            var target = slime.getTarget();
            if (target == null || target.distanceToSqr(slime) > 72 || !slime.onGround()
                    || now < state.getLong(NEXT_PULSE)) return;
            var warning = new net.minecraft.nbt.CompoundTag();
            warning.putLong("At", now + 21);
            warning.putDouble("X", slime.getX());
            warning.putDouble("Y", slime.getY());
            warning.putDouble("Z", slime.getZ());
            state.put(WARNING, warning);
            level.playSound(null, slime.blockPosition(), SoundEvents.MUD_HIT, SoundSource.HOSTILE, 1.2f, 0.62f);
        }
        var warning = state.getCompound(WARNING);
        Vec3 origin = new Vec3(warning.getDouble("X"), warning.getDouble("Y"), warning.getDouble("Z"));
        if (origin.distanceToSqr(slime.position()) > 16) {
            state.remove(WARNING);
            state.putLong(NEXT_PULSE, now + 55);
            return;
        }
        long remaining = warning.getLong("At") - now;
        if (remaining > 0) {
            if (remaining % 5 == 0) ring(level, origin, RADIUS, false);
            return;
        }
        state.remove(WARNING);
        state.putLong(NEXT_PULSE, now + 110);
        if (remaining < -5) return;
        ring(level, origin, RADIUS, true);
        level.playSound(null, BlockPos.containing(origin), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.25f, 0.63f);
        for (var player : level.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class,
                new AABB(origin, origin).inflate(RADIUS, 1.55, RADIUS),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.onGround()
                        && p.position().subtract(origin).horizontalDistanceSqr() <= RADIUS * RADIUS
                        && p.hasLineOfSight(slime))) {
            if (!player.hurt(level.damageSources().mobAttack(slime), 3.0f)) continue;
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 0), slime);
        }
    }

    private static void ring(ServerLevel level, Vec3 origin, double radius, boolean impact) {
        for (int point = 0; point < 28; point++) {
            double angle = 2 * Math.PI * point / 28;
            double x = origin.x + Math.cos(angle) * radius;
            double z = origin.z + Math.sin(angle) * radius;
            double y = origin.y + 0.12;
            if (impact) level.sendParticles(ParticleTypes.SPLASH, x, y, z, 3, 0.18, 0.16, 0.18, 0.08);
            else level.sendParticles(MOSS, x, y, z, 1, 0, 0, 0, 0);
        }
    }
}

