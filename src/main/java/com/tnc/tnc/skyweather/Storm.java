package com.tnc.tnc.skyweather;

import java.util.random.RandomGenerator;

final class Storm {
    static final int BLIZZARD = 4;
    int mode, left, delay, burst, cooldown;
    boolean manual; SkyPhase phase;

    void start(int type, int ticks, boolean forced) {
        mode = type;
        left = ticks;
        manual = forced;
        delay = burst = 0;
        cooldown = 1200;
    }

    boolean advance(RandomGenerator r, boolean winter, boolean thunder, boolean rain) {
        if (mode != 0 && (--left <= 0 || (mode == BLIZZARD && !winter)
                || (!manual && mode != BLIZZARD && !thunder))) {
            start(0, 0, false);
            return true;
        }
        if (mode == 0 && cooldown > 0) cooldown--;
        if (mode == 0 && cooldown == 0) {
            if (winter && rain && r.nextInt(1200) == 0) start(BLIZZARD, 2400, false);
            else if (thunder && !winter) {
                int roll = r.nextInt(10);
                start(roll < 5 ? 1 : roll < 9 ? 2 : 3, 3600, false);
            }
        }
        return false;
    }

    boolean strike(RandomGenerator r) {
        if (mode < 1 || mode > 3 || delay-- > 0) return false;
        if (burst == 0) burst = mode;
        if (--burst > 0) delay = r.nextInt(6, 13) - 1;
        else delay = switch (mode) {
            case 1 -> r.nextInt(240, 401) - 1;
            case 2 -> r.nextInt(140, 221) - 1;
            default -> r.nextInt(80, 141) - 1;
        };
        return true;
    }
}
