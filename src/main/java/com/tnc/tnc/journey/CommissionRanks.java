package com.tnc.tnc.journey;

import java.util.List;

public final class CommissionRanks {
    private static final List<String> TITLES = List.of("初级", "精锐", "勇者", "王级", "圣级", "神级", "传奇");
    private static final int[] LEVELS = {0, 10, 16, 23, 30, 36, 41};
    private static final int[] REPUTATION = {0, 100, 180, 300, 450, 650, 900};

    private CommissionRanks() {}

    public static int maxRank() { return TITLES.size() - 1; }
    public static String title(int rank) { return TITLES.get(rank); }
    public static int requiredLevel(int rank) { return LEVELS[rank]; }
    public static int requiredReputation(int rank) { return REPUTATION[rank]; }
    public static String next(int rank) {
        if (rank == maxRank()) return "已达到最高协会职称";
        return "晋升" + title(rank + 1) + "需冒险 Lv." + requiredLevel(rank + 1)
                + "和" + requiredReputation(rank + 1) + "声望";
    }

    static int grade(int level) {
        if (level >= 41) return 8;
        if (level >= 36) return 7;
        if (level >= 30) return 6;
        if (level >= 23) return 5;
        if (level >= 16) return 4;
        if (level >= 10) return 3;
        return level >= 5 ? 2 : level >= 3 ? 1 : 0;
    }
}
