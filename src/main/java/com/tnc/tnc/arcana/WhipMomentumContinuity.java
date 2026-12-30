// Adapted from Better Whips 3.2.2 (c) 2026 bhsyx, MIT. See META-INF/BetterWhips-LICENSE.txt.
package com.tnc.tnc.arcana;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

final class WhipMomentumContinuity {
    private static final double MIN_LATERAL_SPEED = 1.5;
    private static final double MIN_DIRECTION_COHERENCE = 0.55;

    private WhipMomentumContinuity() {
    }

    public static Continuation analyze(Vec3[] vec3Array, Vec3[] vec3Array2, double d, Vec3 vec3, HumanoidArm humanoidArm) {
        if (vec3Array == null || vec3Array2 == null || vec3Array.length != vec3Array2.length || vec3Array.length < 5 || !Double.isFinite(d) || d <= 1.0E-6 || vec3 == null || humanoidArm == null) {
            return Continuation.NONE;
        }
        Vec3 vec32 = new Vec3(vec3.x, 0.0, vec3.z);
        if (vec32.lengthSqr() < 1.0E-10) {
            return Continuation.NONE;
        }
        vec32 = vec32.normalize();
        Vec3 vec33 = new Vec3(-vec32.z, 0.0, vec32.x);
        int n = vec3Array.length - 2;
        int n2 = Math.max(2, (int)Math.floor((double)(vec3Array.length - 1) * 0.24));
        if (n2 > n) {
            return Continuation.NONE;
        }
        Vec3 vec34 = vec3Array[0].subtract(vec3Array2[0]);
        double d2 = 0.0;
        double d3 = 0.0;
        double d4 = 0.0;
        for (int i = n2; i <= n; ++i) {
            Vec3 vec35 = vec3Array[i];
            Vec3 vec36 = vec3Array2[i];
            if (!WhipMomentumContinuity.finite(vec35) || !WhipMomentumContinuity.finite(vec36)) {
                return Continuation.NONE;
            }
            double d5 = (double)i / (double)(vec3Array.length - 1);
            double d6 = Mth.clamp((double)((d5 - 0.24) / 0.7), (double)0.0, (double)1.0);
            double d7 = 0.35 + 0.65 * (d6 * d6 * (3.0 - 2.0 * d6));
            double d8 = vec35.subtract(vec36).subtract(vec34).dot(vec33) / d;
            d2 += d8 * d7;
            d3 += Math.abs(d8) * d7;
            d4 += d7;
        }
        if (d4 <= 1.0E-9 || d3 <= 1.0E-9) {
            return Continuation.NONE;
        }
        double d9 = d2 / d4;
        double d10 = Math.abs(d2) / d3;
        if (Math.abs(d9) < 1.5 || d10 < 0.55) {
            return new Continuation(false, 1.0, d9, d10);
        }
        double d11 = d9 >= 0.0 ? 1.0 : -1.0;
        double d12 = humanoidArm == HumanoidArm.RIGHT ? 1.0 : -1.0;
        double d13 = -d12 * d11;
        return new Continuation(true, d13, d9, d10);
    }

    private static boolean finite(Vec3 vec3) {
        return vec3 != null && Double.isFinite(vec3.x) && Double.isFinite(vec3.y) && Double.isFinite(vec3.z);
    }

    public record Continuation(boolean active, double swingSign, double lateralSpeed, double coherence) {
        public static final Continuation NONE = new Continuation(false, 1.0, 0.0, 0.0);
    }
}
