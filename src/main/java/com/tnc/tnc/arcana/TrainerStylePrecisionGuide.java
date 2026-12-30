// Adapted from Better Whips 3.2.2 (c) 2026 bhsyx, MIT. See META-INF/BetterWhips-LICENSE.txt.
package com.tnc.tnc.arcana;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class TrainerStylePrecisionGuide {
    private static final double FOLLOW_TOTAL_DELAY_SECONDS = 0.24;
    private static final double FOLLOW_POSITION_ACCEL = 640.0;
    private static final double FOLLOW_VELOCITY_ACCEL = 28.0;
    private static final double FOLLOW_RADIAL_ACCEL = 430.0;
    private static final double FOLLOW_MAX_ACCEL = 4400.0;
    private static final double FOLLOW_TIP_GAIN = 1.18;
    private static final double CROSSHAIR_SOURCE_PROGRESS = 0.3;
    private static final double CROSSHAIR_SWEEP_HALF_SPAN_PROGRESS = 0.34;
    private static final double CROSSHAIR_SWEEP_HALF_ANGLE_RADIANS = Math.toRadians(68.0);
    private static final double ATTACK_SECONDS = 0.5;
    private static final double CROSSHAIR_GATE_WIDTH_PROGRESS = 0.095;
    private static final double CROSSHAIR_GATE_ACCEL = 5200.0;

    private TrainerStylePrecisionGuide() {
    }

    public static void apply(State state, Player player, Vec3[] vec3Array, Vec3[] vec3Array2, Vec3 vec3, double d, double d2, boolean bl, double d3, double d4, double[] dArray, double d5) {
        TrainerStylePrecisionGuide.applyInternal(state, player, vec3Array, vec3Array2, vec3, d, d2, bl, d3, d4, dArray, null, d5);
    }

    public static void apply(State state, Player player, Vec3[] vec3Array, Vec3[] vec3Array2, Vec3 vec3, double d, double d2, boolean bl, double d3, double d4, float[] fArray, double d5) {
        TrainerStylePrecisionGuide.applyInternal(state, player, vec3Array, vec3Array2, vec3, d, d2, bl, d3, d4, null, fArray, d5);
    }

    private static void applyInternal(State state, Player player, Vec3[] vec3Array, Vec3[] vec3Array2, Vec3 vec3, double d, double d2, boolean bl, double d3, double d4, double[] dArray, float[] fArray, double d5) {
        int n = dArray != null ? dArray.length : fArray != null ? fArray.length : 0;
        if (state == null || player == null || vec3Array == null || vec3Array2 == null || n < vec3Array.length - 1 || vec3Array.length < 2 || vec3Array2.length != vec3Array.length) {
            return;
        }
        long l = player.level().getGameTime();
        if (!Double.isFinite(state.lastRawProgress) || d + 1.0E-4 < state.lastRawProgress || state.lastGameTime == Long.MIN_VALUE || l - state.lastGameTime > 2L) {
            state.initialized = false;
        }
        state.lastRawProgress = d;
        state.lastGameTime = l;
        Vec3 vec32 = vec3 != null && vec3.lengthSqr() > 1.0E-10 ? vec3.normalize() : player.getViewVector(1.0f).normalize();
        Vec3 vec33 = player.getEyePosition();
        Vec3 vec34 = TrainerStylePrecisionGuide.crosshairSweepDirection(vec32, d, d2);
        if (!state.initialized) {
            TrainerStylePrecisionGuide.initialize(state, vec33, vec34, vec3Array);
        }
        double d6 = Math.max(1.0E-5, d3);
        double d7 = 0.24 / Math.max(1.0, (double)vec3Array.length - 1.0);
        double d8 = 1.0 - Math.exp(-d6 / d7);
        d8 = Mth.clamp(d8, (double)0.0, (double)1.0);
        for (int i = vec3Array.length - 1; i >= 1; --i) {
            Vec3 vec35 = state.directions[i];
            Vec3 vec36 = state.directions[i - 1];
            Vec3 vec37 = vec35.lerp(vec36, d8);
            if (vec37.lengthSqr() < 1.0E-10) {
                vec37 = vec36;
            }
            Vec3 vec38 = vec37.normalize();
            state.directionDelta[i] = vec38.subtract(vec35);
            state.directions[i] = vec38;
        }
        state.directionDelta[0] = vec34.subtract(state.directions[0]);
        state.directions[0] = vec34;
        double d9 = Mth.clamp((double)vec3Array[0].distanceTo(vec33), (double)0.45, (double)1.15);
        double d10 = 0.0;
        double d11 = bl ? Mth.lerp((double)TrainerStylePrecisionGuide.smoothstep(Mth.clamp((double)(d / 0.18), (double)0.0, (double)1.0)), (double)0.72, (double)1.0) : 1.0;
        Vec3 vec39 = vec33.add(vec34.scale(d9));
        Vec3 vec310 = vec39.subtract(vec3Array[0]).scale(268.8);
        double d12 = vec310.length();
        if (d12 > 2420.0) {
            vec310 = vec310.scale(2420.0 / d12);
        }
        vec3Array[0] = vec3Array[0].add(vec310.scale(d4));
        for (int i = 1; i < vec3Array.length; ++i) {
            double d13 = dArray != null ? dArray[i - 1] : (double)fArray[i - 1];
            double d14 = (double)i / (double)(vec3Array.length - 1);
            double d15 = d9 + (d10 += d13 * d5);
            double d16 = TrainerStylePrecisionGuide.crosshairGate(d, d14);
            Vec3 vec311 = state.directions[i];
            Vec3 vec312 = vec311.lerp(vec32, d16);
            vec312 = vec312.lengthSqr() < 1.0E-10 ? vec32 : vec312.normalize();
            Vec3 vec313 = vec33.add(vec312.scale(d15));
            Vec3 vec314 = vec313.subtract(vec3Array[i]);
            Vec3 vec315 = vec3Array[i].subtract(vec33);
            double d17 = d15 - vec315.length();
            Vec3 vec316 = state.directionDelta[i].scale(d15 / d6);
            Vec3 vec317 = vec3Array[i].subtract(vec3Array2[i]).scale(1.0 / d6);
            Vec3 vec318 = vec316.subtract(vec317);
            Vec3 vec319 = vec3Array[i].subtract(vec33);
            double d18 = Math.max(0.35, vec319.dot(vec32));
            Vec3 vec320 = vec33.add(vec32.scale(d18));
            Vec3 vec321 = vec320.subtract(vec3Array[i]);
            double d19 = Mth.lerp(d14, (double)1.0, (double)1.18);
            Vec3 vec322 = vec314.scale(640.0).add(vec312.scale(d17 * 430.0)).add(vec318.scale(28.0)).add(vec321.scale(5200.0 * d16)).scale(d11 * d19);
            double d20 = vec322.length();
            if (d20 > 4400.0) {
                vec322 = vec322.scale(4400.0 / d20);
            }
            vec3Array[i] = vec3Array[i].add(vec322.scale(d4));
        }
    }

    private static void initialize(State state, Vec3 vec3, Vec3 vec32, Vec3[] vec3Array) {
        Vec3 vec33 = vec32;
        for (int i = 0; i < vec3Array.length; ++i) {
            Vec3 vec34;
            Vec3 vec35 = vec3Array[i].subtract(vec3);
            state.directions[i] = vec34 = vec35.lengthSqr() > 1.0E-10 ? vec35.normalize() : vec33;
            state.directionDelta[i] = Vec3.ZERO;
            vec33 = vec34;
        }
        state.initialized = true;
    }

    private static Vec3 crosshairSweepDirection(Vec3 vec3, double d, double d2) {
        Vec3 vec32 = Math.abs(vec3.y) < 0.94 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(0.0, 0.0, 1.0);
        Vec3 vec33 = vec32.cross(vec3);
        vec33 = vec33.lengthSqr() < 1.0E-10 ? new Vec3(1.0, 0.0, 0.0) : vec33.normalize();
        double d3 = Mth.clamp((double)((d - 0.3) / 0.34), (double)-1.0, (double)1.0);
        double d4 = d3 * CROSSHAIR_SWEEP_HALF_ANGLE_RADIANS * (d2 >= 0.0 ? 1.0 : -1.0);
        Vec3 vec34 = vec3.scale(Math.cos(d4)).add(vec33.scale(Math.sin(d4)));
        return vec34.lengthSqr() > 1.0E-10 ? vec34.normalize() : vec3;
    }

    private static double crosshairGate(double d, double d2) {
        double d3 = 0.48 * Mth.clamp(d2, (double)0.0, (double)1.0);
        double d4 = 0.3 + d3;
        double d5 = (d - d4) / 0.095;
        return Math.exp(-d5 * d5);
    }

    private static double smoothstep(double d) {
        double d2 = Mth.clamp(d, (double)0.0, (double)1.0);
        return d2 * d2 * (3.0 - 2.0 * d2);
    }

    public static final class State {
        private final Vec3[] directions;
        private final Vec3[] directionDelta;
        private boolean initialized;
        private double lastRawProgress = Double.NaN;
        private long lastGameTime = Long.MIN_VALUE;

        public State(int n) {
            if (n < 2) {
                throw new IllegalArgumentException("pointCount must be >= 2");
            }
            this.directions = new Vec3[n];
            this.directionDelta = new Vec3[n];
            for (int i = 0; i < n; ++i) {
                this.directions[i] = Vec3.ZERO;
                this.directionDelta[i] = Vec3.ZERO;
            }
        }

        public void reset() {
            this.initialized = false;
            this.lastRawProgress = Double.NaN;
            this.lastGameTime = Long.MIN_VALUE;
        }
    }
}
