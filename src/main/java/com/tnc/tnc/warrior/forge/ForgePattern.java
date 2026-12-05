package com.tnc.tnc.warrior.forge;

/** First four silhouettes prove thrust, straight blade, wide blade and four-sided forging. */
public enum ForgePattern {
    JIAN("汉式铁剑", "han_iron_jian", 4, new int[]{0,2,1,0,2,0,2,1,0,2,1,1}),
    GUANDAO("偃月刀", "crescent_guandao", 6, new int[]{0,2,1,0,2,0,2,1,0,2,1,1}),
    SPEAR("红缨枪", "red_tassel_spear", 5, new int[]{0,2,1,1,0,2,1,1,0,2,1,1}),
    MACE("四棱铁锏", "iron_jian_mace", 6, new int[]{0,1,2,0,1,2,0,1,2,0,1,2});

    public final String title, item;
    public final int iron;
    private final int[] zones;
    ForgePattern(String title, String item, int iron, int[] zones) {
        this.title = title; this.item = item; this.iron = iron; this.zones = zones;
    }
    public int zone(int stroke) { return zones[Math.max(0, Math.min(11, stroke))]; }
    public boolean heavy(int stroke) {
        return stroke < 3 || this == GUANDAO && stroke < 8 || this == MACE && stroke % 3 == 0;
    }
    public String zoneName(int zone) {
        int i = Math.max(0, Math.min(2, zone));
        return switch (this) {
            case JIAN -> new String[]{"剑根", "剑身", "剑尖"}[i];
            case GUANDAO -> new String[]{"刀根", "刀腹", "弧口与尖"}[i];
            case SPEAR -> new String[]{"枪根", "枪脊", "枪尖"}[i];
            case MACE -> new String[]{"根棱", "中棱", "端棱"}[i];
        };
    }
    public double workLength(int strokes) {
        double p = Math.max(0, Math.min(12, strokes)) / 12.;
        return switch (this) {
            case JIAN -> .56 + .40 * p;
            case GUANDAO -> .50 + .48 * p;
            case SPEAR -> .28 + .28 * p;
            case MACE -> .62 + .34 * p;
        };
    }
    public double workStart(int strokes) { return .5 - workLength(strokes) / 2; }
    public int zoneAt(double localX, int strokes) {
        if (!Double.isFinite(localX)) return -1;
        double t = (localX - workStart(strokes)) / workLength(strokes);
        return t < -1.e-7 || t > 1 + 1.e-7 ? -1 : Math.max(0, Math.min(2, (int)(t * 3)));
    }
    public double zoneCenter(int zone, int strokes) {
        int i = Math.max(0, Math.min(2, zone));
        return workStart(strokes) + (i + .5) * workLength(strokes) / 3;
    }
    public int pose() { return ordinal(); }
    public String poseName() { return new String[]{"斜刃递入", "宽刃平稳递入", "枪尖先入", "转棱冷却"}[ordinal()]; }
}
