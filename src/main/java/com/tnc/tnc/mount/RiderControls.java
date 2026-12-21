package com.tnc.tnc.mount;

/** Shared input math. A positive yaw turns to the right, a positive pitch looks down. */
public final class RiderControls {
    private RiderControls() {}

    public static float wrap(float angle) {
        float a = angle % 360f;
        if (a >= 180) a -= 360;
        if (a < -180) a += 360;
        return a;
    }

    public static float steeringYaw(float camera, float appliedTurn) {
        return wrap(camera - appliedTurn);
    }

    static boolean valid(float yaw, float pitch) {
        return Float.isFinite(yaw) && Math.abs(yaw) <= 180 && Float.isFinite(pitch) && Math.abs(pitch) <= 90;
    }

    record Planar(double x, double z) {}
    static Planar direction(float yaw, double forward, double right) {
        double radians = Math.toRadians(yaw);
        double sin = Math.sin(radians), cos = Math.cos(radians);
        return new Planar(-sin * forward - cos * right, cos * forward - sin * right);
    }

    static int restore(int value, int savedCapacity, int capacity) {
        if (savedCapacity <= 0) return Math.max(0, Math.min(value, capacity));
        return (int)Math.round((double)capacity * Math.max(0, Math.min(value, savedCapacity)) / savedCapacity);
    }

    public static boolean holdJump(int ticks, boolean pressed) {
        return pressed && ticks >= 10;
    }

    public static int barWidth(int original, int available) {
        return Math.min(original + 24, Math.max(original, available));
    }
}
