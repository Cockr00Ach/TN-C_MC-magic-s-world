package com.tnc.tnc.tribe;

/** Pure server-side rules. Target centres are six blocks apart, from north to south. */
final class ArcheryRules {
    enum Turn { PLAYER, AIM, FLIGHT, SCORE }
    static final int SHOTS = 5, GOAL = 5, READY = 60, LIMIT = 90 * 20;
    static int targetZ(int shot) { return -12 + 6 * shot; }

    static int rings(int shot, double y, double z) {
        double radius = Math.hypot(y - 4.5, z - (targetZ(shot) + .5));
        return Math.max(0, 10 - (int)(radius * 4));
    }

    static boolean inField(double x, double z, double halfWidth) {
        return Math.abs(x) <= halfWidth && Math.abs(z) <= halfWidth;
    }

    static int result(int score, int rival, boolean mounted, boolean inside, int ticks) {
        if (!mounted || !inside || rival >= GOAL) return -1;
        if (score >= GOAL) return 1;
        return ticks >= READY + LIMIT ? -1 : 0;
    }

    static final class Round {
        int shots, points, rival;
        int record(int rings, int opponent) {
            if (shots >= SHOTS) throw new IllegalStateException("Round complete");
            points += rings;
            rival += opponent;
            return ++shots < SHOTS ? 0 : points > rival ? 1 : -1;
        }
    }
}
