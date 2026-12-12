package com.tnc.tnc.boss;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Two timed impacts. Warning and damage share the world-space positions captured at windup. */
final class BossPulseCombo {
    private final Vec3 first;
    private final Vec3 second;
    private final boolean water;
    private int age;

    private BossPulseCombo(Vec3 first, Vec3 second, boolean water) {
        this.first = first;
        this.second = second;
        this.water = water;
    }

    static BossPulseCombo tide(LivingEntity target) {
        return new BossPulseCombo(target.position(), target.position(), true);
    }

    static BossPulseCombo fault(Mob boss, LivingEntity target) {
        Vec3 forward = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-forward.z, 0, forward.x).scale(3);
        return new BossPulseCombo(target.position().subtract(side), target.position().add(side), false);
    }

    boolean tick(Mob boss, ServerLevel level) {
        LivingEntity target = boss.getTarget();
        if (target == null || !target.isAlive() || target.level() != level || target.distanceToSqr(boss) > 80 * 80)
            return false;
        age++;
        int firstHit = water ? 18 : 20;
        int hit = age <= firstHit ? firstHit : firstHit + 20;
        if (age <= hit) {
            boolean follow = hit != firstHit;
            Vec3 center = follow ? second : first;
            double inner = water && follow ? 4 : 0;
            double outer = water && follow ? 8 : 4;
            if (age == hit || age % 4 == 1) {
                ring(level, center, outer);
                if (inner > 0) ring(level, center, inner);
            }
            if (age == hit) {
                impact(boss, level, center, inner, outer);
            }
        }
        return age < (water ? 54 : 56);
    }

    private void ring(ServerLevel level, Vec3 at, double radius) {
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            level.sendParticles(water ? ParticleTypes.SPLASH : ParticleTypes.WITCH,
                    at.x + radius * Math.cos(angle), at.y + .2, at.z + radius * Math.sin(angle),
                    2, .08, .16, .08, .02);
        }
    }

    private void impact(Mob boss, ServerLevel level, Vec3 at, double inner, double outer) {
        level.playSound(null, at.x, at.y, at.z, water ? SoundEvents.GENERIC_SPLASH : SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.HOSTILE, 1.6F, water ? .68F : .84F);
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(outer, 3, outer))) {
            if (enemy == boss || !enemy.isAlive() || enemy.isSpectator() || boss.isAlliedTo(enemy)
                    || enemy instanceof Player player && player.isCreative()) continue;
            double distance = enemy.position().subtract(at).horizontalDistance();
            if (distance < inner || distance > outer || !boss.hasLineOfSight(enemy)) continue;
            enemy.hurt(level.damageSources().indirectMagic(boss, boss), water ? 10 : 12);
        }
    }
}
