package com.tnc.tnc.boss.fire.client;

/** Visual density only. Warnings, hit tests and the leading edge are never culled by this budget. */
final class TortoiseFxBudget {
    static final int FLAME_LIFE = 44;
    static final int PER_COLUMN = 460;
    static final int ALL_COLUMNS = 3000;

    private TortoiseFxBudget() {}

    static int detail(double distanceSq, boolean minimal, boolean reduced) {
        if (minimal || distanceSq > 60 * 60) return 0;
        return reduced || distanceSq > 32 * 32 ? 1 : 2;
    }

    static final int IGNITE_TICKS = 8;
    static final int HOLD_END = 50;
    static final int TOTAL_TICKS = 74;

    static int pillarAt(long age, int detail) {
        if (age < 0 || age >= TOTAL_TICKS) return 0;
        int requested = age < IGNITE_TICKS ? 12 : age < 24 ? 36 : age < HOLD_END ? 26
                : (int) Math.round(16.0 * (TOTAL_TICKS - age) / (TOTAL_TICKS - HOLD_END));
        // Leave room for seven overlapping 44-tick histories, even at maximum detail.
        return (requested * (detail + 1) + 9) / 10;
    }

    /** Even on minimum settings retain a continuous, full-width row at the damage radius. */
    static boolean ringLayer(int layer, int detail) {
        return layer == 1 || detail == 2 || (detail == 1 && layer == 2);
    }

    /** Conservative count over the full particle lifetime. Advance even on zero-emission ticks. */
    static final class Window {
        private final int[] totals;
        private int index;
        private int alive;

        Window(int ticks) { totals = new int[ticks]; }

        int alive() { return alive; }

        void advance() {
            index = (index + 1) % totals.length;
            alive -= totals[index];
            totals[index] = 0;
        }

        void add(int count) {
            totals[index] += count;
            alive += count;
        }
    }
}
