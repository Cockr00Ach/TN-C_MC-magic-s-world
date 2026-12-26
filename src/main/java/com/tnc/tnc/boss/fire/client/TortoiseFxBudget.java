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

    static int pillarCount(int requested, int detail) {
        if (requested == 0) return 0;
        return Math.max(1, (requested * (detail == 2 ? 6 : detail == 1 ? 4 : 2) + 17) / 18);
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
