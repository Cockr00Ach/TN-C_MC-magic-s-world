package com.tnc.tnc.warrior.forge;

/** Coordinates shared by the world renderer and server-side steam at the waterline. */
public final class ForgeBathMotion {
    private ForgeBathMotion() {}
    public static final int LIFT_DURATION = 18;

    public static float surfaceY(int water) {
        return .58f + .06f * (Math.max(1, Math.min(10, water)) - 1) / 9;
    }

    public static float tiltDegrees(int pose) {
        return switch (pose) {
            case 1 -> 14f;
            case 2 -> 72f;
            case 3 -> 27f;
            default -> 31f;
        };
    }

    public static float rollDegrees(int pose, float heldTicks) {
        return switch (pose) {
            case 1 -> 26f;
            case 3 -> 90 * smooth((heldTicks - 32) / 32);
            default -> 0;
        };
    }

    public static float immersion(float heldTicks) {
        return smooth(heldTicks / 30);
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static float halfDrop(ForgePattern pattern, int pose, int strokes) {
        return (float) (pattern.workLength(strokes) * .5 * Math.sin(Math.toRadians(tiltDegrees(pose))));
    }

    /** Height of the centre line; even a long blade entered point-first must clear the basin floor. */
    public static float centerY(ForgePattern pattern, int pose, int strokes, int water, float immersion) {
        float waterline = surfaceY(water);
        float drop = halfDrop(pattern, pose, strokes);
        float above = waterline + drop + .12f;
        float below = Math.max(.32f + drop, waterline - drop * .68f);
        return above + (below - above) * immersion;
    }

    public static boolean touchesWater(ForgePattern pattern, int pose, int strokes, int water, float heldTicks) {
        return water > 0 && submerged(pattern, pose, strokes, water, immersion(heldTicks));
    }

    private static boolean submerged(ForgePattern pattern, int pose, int strokes, int water, float immersion) {
        return centerY(pattern, pose, strokes, water, immersion) -
                halfDrop(pattern, pose, strokes) <= surfaceY(water);
    }

    public static float liftProgress(float age) {
        return smooth(age / LIFT_DURATION);
    }

    /** The first frame of the lift in which the tip has cleared the surface. */
    public static boolean tipLeavesWater(ForgePattern pattern, int pose, int strokes, int water, int heldTicks, int age) {
        if (water <= 0 || age < 1 || age > LIFT_DURATION) return false;
        float depth = immersion(heldTicks);
        return submerged(pattern, pose, strokes, water, depth * (1 - liftProgress(age - 1)))
                && !submerged(pattern, pose, strokes, water, depth * (1 - liftProgress(age)));
    }

    public static float tipX(ForgePattern pattern, int pose, int strokes) {
        return .5f + (float) (pattern.workLength(strokes) * .5 * Math.cos(Math.toRadians(tiltDegrees(pose))));
    }

    public static float contactX(ForgePattern pattern, int pose, int strokes, int water, float heldTicks) {
        float height = centerY(pattern, pose, strokes, water, immersion(heldTicks)) - surfaceY(water);
        double angle = Math.toRadians(tiltDegrees(pose));
        double halfLength = pattern.workLength(strokes) * .5;
        double along = Math.max(-halfLength, Math.min(halfLength, height / Math.sin(angle)));
        return .5f + (float) (along * Math.cos(angle));
    }
}
