// Adapted from Better Whips 3.2.2 (c) 2026 bhsyx, MIT. See META-INF/BetterWhips-LICENSE.txt.
package com.tnc.tnc.arcana;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class WhipBlockCollision {
    public static final double CONTACT_SKIN = 0.0125;
    private static final double BROADPHASE_MARGIN = 0.22;
    private static final long MAX_BROADPHASE_BLOCK_CELLS = 512L;
    private static final long MAX_BROADPHASE_AXIS_CELLS = 64L;
    private static final int MAX_TICK_CACHE_ENTRIES = 2048;
    private static final double[] MATERIAL_SAMPLES = new double[]{0.0, 0.25, 0.5, 0.75, 1.0};

    private WhipBlockCollision() {
    }

    public static SegmentEnvironment[] buildBroadphase(Level level, Vec3[] vec3Array, Vec3[] vec3Array2, double[] dArray, double d) {
        return WhipBlockCollision.buildBroadphase(level, vec3Array, vec3Array2, dArray, d, null);
    }

    public static SegmentEnvironment[] buildBroadphase(Level level, Vec3[] vec3Array, Vec3[] vec3Array2, double[] dArray, double d, TickCache tickCache) {
        int n = Math.min(dArray.length, Math.min(vec3Array.length, vec3Array2.length) - 1);
        SegmentEnvironment[] segmentEnvironmentArray = new SegmentEnvironment[n];
        for (int i = 0; i < n; ++i) {
            double d2 = dArray[i] * (i == n - 1 ? Math.max(1.0, d) : 1.0);
            AABB aABB = new AABB(vec3Array[i], vec3Array[i + 1]).minmax(new AABB(vec3Array2[i], vec3Array2[i + 1])).inflate(d2 + 0.0125 + 0.22);
            segmentEnvironmentArray[i] = WhipBlockCollision.collect(level, aABB, tickCache);
        }
        return segmentEnvironmentArray;
    }

    private static SegmentEnvironment collect(Level level, AABB aABB, TickCache tickCache) {
        if (!(WhipBlockCollision.finite(aABB.minX) && WhipBlockCollision.finite(aABB.minY) && WhipBlockCollision.finite(aABB.minZ) && WhipBlockCollision.finite(aABB.maxX) && WhipBlockCollision.finite(aABB.maxY) && WhipBlockCollision.finite(aABB.maxZ))) {
            return SegmentEnvironment.EMPTY;
        }
        int n = Mth.floor((double)aABB.minX);
        int n2 = Math.max(level.getMinBuildHeight(), Mth.floor((double)aABB.minY));
        int n3 = Mth.floor((double)aABB.minZ);
        int n4 = Mth.floor((double)aABB.maxX);
        int n5 = Math.min(level.getMaxBuildHeight() - 1, Mth.floor((double)aABB.maxY));
        int n6 = Mth.floor((double)aABB.maxZ);
        if (n5 < n2) {
            return SegmentEnvironment.EMPTY;
        }
        long l = (long)n4 - (long)n + 1L;
        long l2 = (long)n5 - (long)n2 + 1L;
        long l3 = (long)n6 - (long)n3 + 1L;
        if (l <= 0L || l2 <= 0L || l3 <= 0L || l > 64L || l2 > 64L || l3 > 64L || l > 512L / l2 || l * l2 > 512L / l3) {
            return SegmentEnvironment.EMPTY;
        }
        ArrayList<AABB> arrayList = null;
        for (BlockPos blockPos : BlockPos.betweenClosed((int)n, (int)n2, (int)n3, (int)n4, (int)n5, (int)n6)) {
            List<AABB> list = tickCache != null ? tickCache.collisionBoxes(level, blockPos) : WhipBlockCollision.worldCollisionBoxes(level, blockPos);
            for (AABB aABB2 : list) {
                if (!aABB2.intersects(aABB)) continue;
                if (arrayList == null) {
                    arrayList = new ArrayList<AABB>();
                }
                arrayList.add(aABB2);
            }
        }
        return arrayList == null ? SegmentEnvironment.EMPTY : new SegmentEnvironment(Collections.unmodifiableList(arrayList));
    }

    private static boolean finite(double d) {
        return Double.isFinite(d);
    }

    private static List<AABB> worldCollisionBoxes(Level level, BlockPos blockPos) {
        if (!level.hasChunkAt(blockPos)) {
            return List.of();
        }
        BlockState blockState = level.getBlockState(blockPos);
        if (blockState.isAir()) {
            return List.of();
        }
        VoxelShape voxelShape = blockState.getCollisionShape((BlockGetter)level, blockPos);
        if (voxelShape.isEmpty()) {
            return List.of();
        }
        ArrayList<AABB> arrayList = new ArrayList<AABB>();
        for (AABB aABB : voxelShape.toAabbs()) {
            arrayList.add(aABB.move((double)blockPos.getX(), (double)blockPos.getY(), (double)blockPos.getZ()));
        }
        return arrayList.isEmpty() ? List.of() : List.copyOf(arrayList);
    }

    public static SegmentContact findContact(SegmentEnvironment segmentEnvironment, Vec3 vec3, Vec3 vec32, Vec3 vec33, Vec3 vec34, double d, double d2) {
        double d3;
        Vec3 tangent;
        if (segmentEnvironment == null || segmentEnvironment.solids.isEmpty()) {
            return null;
        }
        Candidate candidate = null;
        double d4 = d + 0.0125;
        for (AABB aABB2 : segmentEnvironment.solids) {
            AABB aABB3 = aABB2.inflate(d4);
            for (double d5 : MATERIAL_SAMPLES) {
                Vec3 vec35;
                Vec3 vec36 = vec3.lerp(vec32, d5);
                Entry entry = WhipBlockCollision.sweepPointAabb(vec36, vec35 = vec33.lerp(vec34, d5), aABB3);
                if (entry == null || candidate != null && !(entry.toi < candidate.entry.toi) && (!(Math.abs(entry.toi - candidate.entry.toi) < 1.0E-8) || !(entry.pushDistance > candidate.entry.pushDistance))) continue;
                candidate = new Candidate(d5, vec36, vec35, aABB2, entry);
            }
        }
        if (candidate == null) {
            return null;
        }
        Vec3 vec37 = candidate.from.lerp(candidate.to, candidate.entry.toi);
        if (candidate.entry.pushDistance > 0.0) {
            vec37 = vec37.add(candidate.entry.normal.scale(candidate.entry.pushDistance));
        }
        if ((d3 = (tangent = candidate.to.subtract(vec37)).dot(candidate.entry.normal)) < 0.0) {
            tangent = tangent.subtract(candidate.entry.normal.scale(d3));
        }
        tangent = tangent.scale(d2);
        Vec3 vec38 = vec37.add(candidate.entry.normal.scale(0.0125)).add(tangent);
        Vec3 vec39 = vec38.subtract(candidate.to);
        Vec3 vec310 = vec37.subtract(candidate.entry.normal.scale(d));
        return new SegmentContact(candidate.sample, candidate.entry.toi, candidate.entry.normal, vec39, vec310);
    }

    public static Entry sweepPointAabb(Vec3 vec3, Vec3 vec32, AABB aABB) {
        Vec3 vec33 = vec32.subtract(vec3);
        if (aABB.contains(vec3)) {
            Exit exit = WhipBlockCollision.nearestExit(vec3, aABB);
            if (exit.distance <= 0.018750000000000003 && vec33.dot(exit.normal) >= -1.0E-9) {
                return null;
            }
            return new Entry(0.0, exit.normal, exit.distance);
        }
        double d = 0.0;
        double d2 = 1.0;
        Vec3 vec34 = Vec3.ZERO;
        AxisHit axisHit = WhipBlockCollision.axis(vec3.x, vec33.x, aABB.minX, aABB.maxX, new Vec3(-1.0, 0.0, 0.0), new Vec3(1.0, 0.0, 0.0));
        if (axisHit == null) {
            return null;
        }
        if (axisHit.enter > d) {
            d = axisHit.enter;
            vec34 = axisHit.enterNormal;
        }
        if (d > (d2 = Math.min(d2, axisHit.exit))) {
            return null;
        }
        AxisHit axisHit2 = WhipBlockCollision.axis(vec3.y, vec33.y, aABB.minY, aABB.maxY, new Vec3(0.0, -1.0, 0.0), new Vec3(0.0, 1.0, 0.0));
        if (axisHit2 == null) {
            return null;
        }
        if (axisHit2.enter > d) {
            d = axisHit2.enter;
            vec34 = axisHit2.enterNormal;
        }
        if (d > (d2 = Math.min(d2, axisHit2.exit))) {
            return null;
        }
        AxisHit axisHit3 = WhipBlockCollision.axis(vec3.z, vec33.z, aABB.minZ, aABB.maxZ, new Vec3(0.0, 0.0, -1.0), new Vec3(0.0, 0.0, 1.0));
        if (axisHit3 == null) {
            return null;
        }
        if (axisHit3.enter > d) {
            d = axisHit3.enter;
            vec34 = axisHit3.enterNormal;
        }
        if (d > (d2 = Math.min(d2, axisHit3.exit)) || d < 0.0 || d > 1.0) {
            return null;
        }
        if (vec34.lengthSqr() < 1.0E-12) {
            Vec3 vec35 = vec33.lengthSqr() < 1.0E-12 ? new Vec3(0.0, 1.0, 0.0) : vec33.normalize().scale(-1.0);
            vec34 = WhipBlockCollision.dominantAxis(vec35);
        }
        return new Entry(d, vec34, 0.0);
    }

    private static AxisHit axis(double d, double d2, double d3, double d4, Vec3 vec3, Vec3 vec32) {
        if (Math.abs(d2) < 1.0E-12) {
            return d >= d3 && d <= d4 ? new AxisHit(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Vec3.ZERO) : null;
        }
        double d5 = (d3 - d) / d2;
        double d6 = (d4 - d) / d2;
        Vec3 vec33 = vec3;
        if (d5 > d6) {
            double d7 = d5;
            d5 = d6;
            d6 = d7;
            vec33 = vec32;
        }
        return new AxisHit(d5, d6, vec33);
    }

    private static Exit nearestExit(Vec3 vec3, AABB aABB) {
        double d = Math.abs(vec3.x - aABB.minX);
        double d2 = Math.abs(aABB.maxX - vec3.x);
        double d3 = Math.abs(vec3.y - aABB.minY);
        double d4 = Math.abs(aABB.maxY - vec3.y);
        double d5 = Math.abs(vec3.z - aABB.minZ);
        double d6 = Math.abs(aABB.maxZ - vec3.z);
        double d7 = d;
        Vec3 vec32 = new Vec3(-1.0, 0.0, 0.0);
        if (d2 < d7) {
            d7 = d2;
            vec32 = new Vec3(1.0, 0.0, 0.0);
        }
        if (d3 < d7) {
            d7 = d3;
            vec32 = new Vec3(0.0, -1.0, 0.0);
        }
        if (d4 < d7) {
            d7 = d4;
            vec32 = new Vec3(0.0, 1.0, 0.0);
        }
        if (d5 < d7) {
            d7 = d5;
            vec32 = new Vec3(0.0, 0.0, -1.0);
        }
        if (d6 < d7) {
            d7 = d6;
            vec32 = new Vec3(0.0, 0.0, 1.0);
        }
        return new Exit(vec32, d7);
    }

    private static Vec3 dominantAxis(Vec3 vec3) {
        double d = Math.abs(vec3.x);
        double d2 = Math.abs(vec3.y);
        double d3 = Math.abs(vec3.z);
        if (d >= d2 && d >= d3) {
            return new Vec3(Math.copySign(1.0, vec3.x), 0.0, 0.0);
        }
        if (d2 >= d3) {
            return new Vec3(0.0, Math.copySign(1.0, vec3.y), 0.0);
        }
        return new Vec3(0.0, 0.0, Math.copySign(1.0, vec3.z));
    }

    public static final class TickCache {
        private final Map<Long, List<AABB>> collisionBoxes = new HashMap<Long, List<AABB>>();

        public List<AABB> collisionBoxes(Level level, BlockPos blockPos) {
            long l = blockPos.asLong();
            List<AABB> list = this.collisionBoxes.get(l);
            if (list != null) {
                return list;
            }
            List<AABB> list2 = WhipBlockCollision.worldCollisionBoxes(level, blockPos);
            if (this.collisionBoxes.size() < 2048) {
                this.collisionBoxes.put(l, list2);
            }
            return list2;
        }
    }

    public static final class SegmentEnvironment {
        private static final SegmentEnvironment EMPTY = new SegmentEnvironment(List.of());
        private final List<AABB> solids;

        private SegmentEnvironment(List<AABB> list) {
            this.solids = list;
        }
    }

    public record Entry(double toi, Vec3 normal, double pushDistance) {
    }

    private record Candidate(double sample, Vec3 from, Vec3 to, AABB solid, Entry entry) {
    }

    public record SegmentContact(double sample, double toi, Vec3 normal, Vec3 correction, Vec3 surfacePoint) {
    }

    private record Exit(Vec3 normal, double distance) {
    }

    private record AxisHit(double enter, double exit, Vec3 enterNormal) {
    }
}
