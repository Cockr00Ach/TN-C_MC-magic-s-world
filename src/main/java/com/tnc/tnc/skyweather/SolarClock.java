package com.tnc.tnc.skyweather;

/** Convert the local sky angle only. The game clock, moon phase and timers stay vanilla. */
public final class SolarClock {
    private static final int DAY = 24000;
    // Vanilla DimensionType.timeOfDay reaches 0.25 turns at tick 12786.
    private static final int HORIZON = 6786;
    private static volatile Binding server, client;
    private record Binding(Object type, int offset) {}

    static void bindServer(Object type, int offset) {
        Binding old = server;
        if (old == null || old.type != type || old.offset != offset) server = new Binding(type, offset);
    }
    static void bindClient(Object type, int offset) {
        client = type == null ? null : new Binding(type, offset);
    }
    public static long localTime(Object type, long ticks) {
        Binding binding = server;
        if (binding == null || binding.type != type) binding = client;
        return binding != null && binding.type == type ? map(ticks, binding.offset) : ticks;
    }

    static int daylight(SkyPhase phase) {
        return switch (phase) {
            case MID_SUMMER -> 15600;
            case EARLY_SUMMER, LATE_SUMMER -> 14400;
            case LATE_SPRING, EARLY_AUTUMN -> 13200;
            case MID_SPRING, MID_AUTUMN -> 12000;
            case EARLY_SPRING, LATE_AUTUMN -> 10800;
            case EARLY_WINTER, LATE_WINTER -> 9600;
            case MID_WINTER -> 8400;
        };
    }

    static long map(long ticks, int offset) {
        // Use midnight boundaries so a new day length never jumps at sunrise.
        int t = Math.floorMod(ticks, DAY);
        long day = Math.floorDiv(ticks, DAY) + (t >= 18000 ? 1 : 0);
        int half = daylight(SkyPhase.at(day + offset)) / 2;
        int delta = (t >= 18000 ? t - DAY : t) - 6000;
        int distance = Math.abs(delta);
        double mapped = distance <= half
            ? distance * (double) HORIZON / half
            : HORIZON + (distance - half) * (12000.0 - HORIZON) / (12000 - half);
        return ticks - delta + Integer.signum(delta) * Math.round(mapped);
    }
}
