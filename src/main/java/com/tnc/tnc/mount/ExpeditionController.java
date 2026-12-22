package com.tnc.tnc.mount;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.tnc.tnc.mount.VoyageMotion.*;
import static com.tnc.tnc.mount.VoyageKind.*;

/** World queries and effects are performed only from server travel(). No client target is trusted. */
final class ExpeditionController {
    private final VoyageMount mount;
    private final ExpeditionMotion m;
    private final Level level;
    private Vec3 start, ledge;
    private Direction face;
    private final List<Echo> echoes = new ArrayList<>(24);
    private int echoTicks;
    private record Echo(Vec3 hit, Vec3 tangent, int delay) {}

    ExpeditionController(VoyageMount mount, ExpeditionMotion motion) {
        this.mount = mount;
        this.m = motion;
        this.level = mount.level();
    }

    void reset() {
        start = ledge = null;
        face = null;
        echoTicks = 0;
        echoes.clear();
    }

    float yaw(float error) {
        if (m.latched && face != null) return face.toYRot();
        if (m.onArc || m.burst > 0) return mount.getYRot();
        // Strafing and reversing must not inherit a lagging vehicle heading.
        if (m.kind == HUMMINGBIRD || m.kind == CRAB) return mount.getYRot() + error;
        float rate = switch (m.kind) {
            case WHALE -> 4;
            default -> 10;
        };
        return mount.getYRot() + Mth.clamp(error, -rate, rate);
    }

    private boolean water(Vec3 at) {
        BlockPos b = BlockPos.containing(at);
        return mount.water(b) && at.y < b.getY() + level.getFluidState(b).getHeight(level, b);
    }

    private boolean standable(Vec3 feet) {
        // Check both sides of the landing footprint, including support lost in mid-air.
        for (int i = 0; i < 4; ++i) {
            BlockPos below = BlockPos.containing(feet.add((i & 1) == 0 ? -.41 : .41, -.05,
                    (i & 2) == 0 ? -.41 : .41));
            if (!level.hasChunkAt(below) || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                    || !level.getFluidState(below.above()).isEmpty()) return false;
        }
        return true;
    }

    private Vec3 point(Vec3 from, Vec3 to, double t) {
        return new Vec3(Mth.lerp(t, from.x, to.x),
                from.y + ExpeditionMotion.arcHeight(to.y - from.y, t), Mth.lerp(t, from.z, to.z));
    }

    private boolean clearPath(Player rider, Vec3 to, int duration) {
        Vec3 from = mount.position();
        AABB body = mount.getBoundingBox().deflate(.002);
        AABB seat = rider.getBoundingBox().deflate(.02);
        Vec3 last = Vec3.ZERO;
        for (int i = 1; i <= duration; ++i) {
            Vec3 offset = point(from, to, (double)i / duration).subtract(from);
            if (!mount.clear(body.move(last).minmax(body.move(offset)))
                    || !mount.clear(seat.move(last).minmax(seat.move(offset)))) return false;
            last = offset;
        }
        return true;
    }

    private boolean launch(Player rider, Vec3 ahead) {
        Vec3 from = mount.position();
        double best = Double.POSITIVE_INFINITY;
        Vec3 target = null;
        // Prefer an elevated surface near the sightline. A flat runway isn't a ledge.
        for (int dist = 3; dist <= 10; ++dist) {
            Vec3 end = from.add(ahead.scale(dist));
            for (int y = Mth.floor(from.y + 6); y >= Mth.ceil(from.y - 6); --y) {
                double rise = y - from.y;
                Vec3 to = new Vec3(end.x, y, end.z);
                if (Math.abs(rise) < .45 || !standable(to)) continue;
                double score = Math.abs(Math.toDegrees(Math.atan2(rise, dist)) + rider.getXRot())
                        + (rise < 0 ? 16 : 0) + Math.abs(8 - dist);
                if (score >= best || !mount.clear(mount.getBoundingBox().deflate(.002).move(to.subtract(from)))) continue;
                best = score;
                target = to;
            }
        }
        if (target == null) return false;
        int ticks = ExpeditionMotion.arcTicks(target.subtract(from).horizontalDistance());
        if (!clearPath(rider, target, ticks)) return false;
        start = from;
        ledge = target;
        m.pounce(ticks);
        mount.playSound(SoundEvents.PHANTOM_SWOOP, .65f, .82f);
        return true;
    }

    private Vec3 griffin(Player pilot, int keys, Vec3 ahead, boolean allowed, int bank) {
        boolean space = allowed && held(keys, UP) && mount.onGround()
                && mount.clear(mount.getBoundingBox().deflate(.015).expandTowards(0, 2.2, 0));
        if (m.onArc && (!standable(ledge) || !mount.clear(mount.getBoundingBox().deflate(.002)
                .move(ledge.subtract(mount.position()))))) m.collision(true, true);
        if (pilot != null && allowed && m.canPounce(keys) && !launch(pilot, ahead))
            pilot.displayClientMessage(Component.translatable("message.tnc.voyage.ledge"), true);
        Pose old = m.pose;
        m.griffin(keys, mount.onGround(), pilot != null, allowed, space, bank);
        if (m.onArc) {
            Vec3 delta = point(start, ledge, (double)m.arcTick / m.arcDuration).subtract(mount.position());
            // Never compensate for a teleport, knockback or blocked step with a large snap.
            if (delta.lengthSqr() > 2.25) {
                m.collision(true, true);
                return Vec3.ZERO;
            }
            return m.arcTick == m.arcDuration ? delta.add(0, -.03, 0) : delta;
        }
        if (m.pose == Pose.LAND && old != m.pose) mount.playSound(SoundEvents.STONE_STEP, .75f, .8f);
        if (m.transition == 7 && m.pose == Pose.TAKEOFF || m.pose == Pose.FLIGHT && mount.tickCount % 20 == 0)
            mount.playSound(SoundEvents.PHANTOM_FLAP, .48f, .77f);
        return null;
    }

    private void bird(Player pilot, int keys, boolean allowed) {
        boolean room = !m.flying && held(keys, UP)
                && mount.clear(mount.getBoundingBox().deflate(.015).expandTowards(0, 2, 0));
        boolean mode = m.precise;
        m.bird(keys, mount.onGround(), pilot != null, allowed, room);
        if (mode != m.precise) mount.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .45f, m.precise ? 1.65f : 1);
        if (m.burst == ExpeditionMotion.DART_TICKS - 1) mount.playSound(SoundEvents.PHANTOM_SWOOP, .42f, 1.9f);
        if (m.flying && mount.tickCount % 18 == 0 && m.pose != Pose.GLIDE)
            mount.playSound(SoundEvents.PHANTOM_FLAP, m.pose == Pose.HOVER ? .09f : .19f, 1.96f);
    }

    boolean beakClear(Vec3 step, Vec3 ahead) {
        Vec3 tip = mount.position().add(ahead.scale(1.04)).add(0, 1.19, 0);
        AABB sweep = new AABB(tip, tip.add(step)).inflate(.08).expandTowards(ahead.scale(-.54));
        return mount.clear(sweep);
    }

    private void ping(Vec3 ahead) {
        echoTicks = 60;
        echoes.clear();
        Vec3 origin = mount.position().add(0, 1.5, 0);
        for (int ray = 0; ray < 24; ray++) {
            double angle = Math.toRadians((ray % 8 - 3.5) * 180 / 7);
            double slope = Math.toRadians(switch (ray / 8) { case 0 -> 0; case 1 -> -32; default -> -68; });
            Vec3 horizontal = ahead.yRot((float)angle);
            Vec3 direction = horizontal.scale(Math.cos(slope)).add(0, Math.sin(slope), 0);
            // A ray stops at the first collision and never requests a chunk to be loaded.
            int range = 0;
            for (int n = 1; n <= 48; n++) {
                BlockPos b = BlockPos.containing(origin.add(direction.scale(n)));
                if (!level.hasChunksAt(b.offset(-1, 0, -1), b.offset(1, 0, 1))
                        || !level.getWorldBorder().isWithinBounds(b)) break;
                range = n;
            }
            if (range == 0) continue;
            var hit = level.clip(new ClipContext(origin, origin.add(direction.scale(range)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mount));
            if (hit.getType() != HitResult.Type.BLOCK) continue;
            Vec3 marker = hit.getLocation().subtract(direction.scale(.3));
            echoes.add(new Echo(marker, new Vec3(horizontal.z, 0, -horizontal.x),
                    (int)(origin.distanceTo(marker) * .75)));
        }
        mount.playSound(SoundEvents.CONDUIT_AMBIENT_SHORT, .9f, .5f);
    }

    private void echo(ServerPlayer rider) {
        int elapsed = 60 - echoTicks--;
        for (var e : echoes) {
            if (elapsed < e.delay || (elapsed - e.delay) % 8 != 0 || elapsed - e.delay > 16) continue;
            for (int j = -2; j <= 2; j++) {
                Vec3 p = e.hit.add(e.tangent.scale(j * .26)).add(0, -.045 * j * j, 0);
                if (water(p)) ((ServerLevel)level).sendParticles(rider, ParticleTypes.GLOW, true,
                        p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private boolean breathingRoom(Vec3 vent) {
        BlockPos p = BlockPos.containing(vent);
        if (!level.hasChunkAt(p) || water(vent)) return false;
        // A partially filled top cell is breathable only with air directly above it.
        return level.getBlockState(p).isAir() || mount.water(p) && level.getBlockState(p.above()).isAir();
    }

    private boolean openAbove() {
        AABB body = mount.getBoundingBox().deflate(.015);
        for (int dy = 1; dy <= 64 && body.maxY + dy < level.getMaxBuildHeight(); dy++) {
            if (!mount.clear(body.move(0, dy, 0))) return false;
            Vec3 top = mount.position().add(0, 2.26 + dy, 0);
            if (level.getBlockState(BlockPos.containing(top)).isAir()) return true;
        }
        return false;
    }

    private void whale(Player pilot, int keys, Vec3 ahead, int bank) {
        Vec3 pos = mount.position();
        boolean wet = water(pos.add(0, .16, 0)) || water(pos.add(0, 1, 0));
        Vec3 hole = pos.add(ahead.scale(1.68)).add(0, 2.26, 0);
        boolean vent = breathingRoom(hole);
        BlockPos top = mount.blockPosition();
        for (int i = 0; i < 5 && mount.water(top); i++) top = top.above();
        double surface = top.getY();
        if (mount.water(top.below())) surface += level.getFluidState(top.below()).getHeight(level, top.below()) - 1;
        int before = m.reserve;
        boolean narrow = wet && held(keys, FORWARD) && !mount.clear(mount.getBoundingBox()
                .deflate(.03).inflate(.35, 0, .35).expandTowards(ahead.scale(1.4)));
        m.whale(keys, wet, vent, surface - 2.05 - pos.y, narrow, bank);
        if (m.sounded) ping(ahead);
        if (echoTicks > 0 && pilot instanceof ServerPlayer player) echo(player);
        if (m.exhaled) {
            mount.playSound(SoundEvents.DOLPHIN_SPLASH, .8f, .54f);
            ((ServerLevel)level).sendParticles(ParticleTypes.SPLASH, hole.x, hole.y, hole.z, 22, .22, .55, .22, .19);
        }
        if (pilot != null && before > m.reserve) {
            if (before == m.kind.capacity / 4 + 1) pilot.displayClientMessage(Component.translatable("message.tnc.voyage.low_air"), true);
            if (before == m.kind.capacity / 10 + 1 || m.reserve < m.kind.capacity / 10 && mount.tickCount % 80 == 0)
                pilot.displayClientMessage(Component.translatable(openAbove()
                        ? "message.tnc.voyage.surface" : "message.tnc.voyage.roof"), true);
        }
    }

    private boolean wall(Vec3 pos, Direction normal) {
        Vec3 front = Vec3.atLowerCornerOf(normal.getNormal());
        Vec3 side = new Vec3(-front.z, 0, front.x);
        double radius = mount.getBbWidth() * .5;
        for (int i = 0; i < 4; ++i) {
            Vec3 contact = pos.add(side.scale((i & 1) == 0 ? -.64 : .64)).add(0, (i & 2) == 0 ? .1 : 1.08, 0);
            Vec3 waterSide = contact.add(front.scale(radius - .08));
            BlockPos rock = BlockPos.containing(contact.add(front.scale(radius + .38)));
            if (!water(waterSide) || !level.hasChunkAt(rock)
                    || !level.getBlockState(rock).isFaceSturdy(level, rock, normal.getOpposite())) return false;
        }
        return true;
    }

    private void crab(Player pilot, int keys, Vec3 pos) {
        boolean wet = water(pos.add(0, .24, 0));
        boolean floor = level.getBlockCollisions(mount, mount.getBoundingBox().deflate(.07, 0, .07)
                .move(0, -.06, 0)).iterator().hasNext();
        boolean before = m.latched;
        if (!before) face = Direction.fromYRot(mount.getYRot());
        boolean supported = wet && (before || m.pressed(keys)) && wall(pos, face);
        Vec3 front = Vec3.atLowerCornerOf(face.getNormal());
        double side = (held(keys, RIGHT) ? .4 : 0) - (held(keys, LEFT) ? .4 : 0);
        double rise = (held(keys, UP) ? .2 : 0) - (held(keys, DOWN) ? .2 : 0);
        Vec3 slide = new Vec3(-front.z, 0, front.x).scale(side);
        boolean lateral = supported && side != 0 && wall(pos.add(slide), face)
                && mount.clear(mount.getBoundingBox().deflate(.01).move(slide));
        Vec3 next = (lateral ? slide : Vec3.ZERO).add(0, rise, 0);
        boolean climb = supported && rise != 0 && wall(pos.add(next), face)
                && mount.clear(mount.getBoundingBox().deflate(.01).move(next));
        if (!before && m.pressed(keys) && !supported && pilot != null)
            pilot.displayClientMessage(Component.translatable("message.tnc.voyage.wall"), true);
        m.crab(keys, wet, floor, supported, lateral, climb);
        mount.setMaxUpStep(wet && floor && !m.latched ? 1f : .15f);
        if (before != m.latched) mount.playSound(SoundEvents.STONE_STEP, .67f, m.latched ? .74f : 1.35f);
        if (m.latched) mount.setYRot(face.toYRot());
        if (m.supported && pilot != null && mount.tickCount % 10 == 0) {
            Vec3 tip = pos.add(0, .95, 0).add(mount.getLookAngle().scale(.9));
            ((ServerLevel)level).sendParticles(ParticleTypes.GLOW, tip.x, tip.y, tip.z, 2, .18, .03, .12, .01);
        }
    }

    Vec3 step(Player pilot, int keys, boolean allowed, int bank) {
        if (m.cooldown > 0) m.cooldown--;
        Vec3 ahead = Vec3.directionFromRotation(0, mount.getYRot());
        switch (m.kind) {
            case GRIFFIN -> {
                Vec3 arc = griffin(pilot, keys, ahead, allowed, bank);
                if (arc != null) return arc;
            }
            case HUMMINGBIRD -> bird(pilot, keys, allowed);
            case WHALE -> whale(pilot, keys, ahead, bank);
            case CRAB -> {
                crab(pilot, keys, mount.position());
            }
            default -> throw new IllegalStateException();
        }
        var planar = RiderControls.direction(mount.getYRot(), m.speed, m.lateral);
        return new Vec3(planar.x(), m.vertical, planar.z());
    }
}
