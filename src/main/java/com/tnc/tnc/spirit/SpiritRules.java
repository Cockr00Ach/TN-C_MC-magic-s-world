package com.tnc.tnc.spirit;

final class SpiritRules {
    static final int REGEN = 3;
    static final int DAMAGE = 10;
    // Carry fractional points across pulses, even for players regenerating only one point.
    static long bonus(int base, int count, int carry) {
        return (long) base * count * REGEN + carry;
    }
    static boolean daylight(float solarAngle) {
        return solarAngle < .25f || solarAngle >= .75f;
    }
}
